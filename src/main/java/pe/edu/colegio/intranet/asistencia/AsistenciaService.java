package pe.edu.colegio.intranet.asistencia;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.colegio.intranet.academico.AsignacionDocenteRepository;
import pe.edu.colegio.intranet.academico.BloqueHorario;
import pe.edu.colegio.intranet.academico.BloqueHorarioRepository;
import pe.edu.colegio.intranet.alumno.AlumnoService;
import pe.edu.colegio.intranet.asistencia.dto.AsistenciaDtos.AsistenciaRequest;
import pe.edu.colegio.intranet.asistencia.dto.AsistenciaDtos.AsistenciaResponse;
import pe.edu.colegio.intranet.asistencia.dto.AsistenciaDtos.AsistenciaUpdateRequest;
import pe.edu.colegio.intranet.docente.Docente;
import pe.edu.colegio.intranet.docente.DocenteRepository;
import pe.edu.colegio.intranet.matricula.EstadoMatricula;
import pe.edu.colegio.intranet.matricula.Matricula;
import pe.edu.colegio.intranet.matricula.MatriculaService;
import pe.edu.colegio.intranet.shared.exception.BusinessException;
import pe.edu.colegio.intranet.shared.exception.ResourceNotFoundException;

@Service
@Transactional(readOnly = true)
public class AsistenciaService {

    private final AsistenciaRepository asistenciaRepository;
    private final MatriculaService matriculaService;
    private final AlumnoService alumnoService;
    private final BloqueHorarioRepository bloquesHorario;
    private final DocenteRepository docenteRepository;
    private final AsignacionDocenteRepository asignacionRepository;

    public AsistenciaService(AsistenciaRepository asistenciaRepository, MatriculaService matriculaService,
                             DocenteRepository docenteRepository, AsignacionDocenteRepository asignacionRepository,
                             AlumnoService alumnoService, BloqueHorarioRepository bloquesHorario) {
        this.asistenciaRepository = asistenciaRepository;
        this.matriculaService = matriculaService;
        this.alumnoService = alumnoService;
        this.bloquesHorario = bloquesHorario;
        this.docenteRepository = docenteRepository;
        this.asignacionRepository = asignacionRepository;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AsistenciaResponse registrar(AsistenciaRequest r, Authentication auth) {
        Matricula matricula = matriculaService.bloquearParaAsistencia(r.matriculaId());

        if (matricula.getEstado() != EstadoMatricula.ACTIVA) {
            throw new BusinessException("La matrícula no está activa");
        }

        if (r.fecha().isAfter(LocalDate.now(ZoneId.of("America/Lima")))) {
            throw new BusinessException("No se puede registrar asistencia de una fecha futura");
        }

        BloqueHorario bloque = r.bloqueHorarioId() == null ? null : validarBloque(r, matricula, auth);
        if (bloque == null) verificarAula(matricula, auth);
        long bloqueId = bloque == null ? 0L : bloque.getId();
        Asistencia a = asistenciaRepository.findByMatricula_IdAndFechaAndBloqueHorarioId(
                matricula.getId(), r.fecha(), bloqueId).orElseGet(Asistencia::new);
        a.setMatricula(matricula);
        a.setFecha(r.fecha());
        if (bloque != null && a.getId() == null) {
            a.setBloqueHorarioId(bloqueId);
            a.setCursoClase(bloque.getAsignacion().getCurso().getNombre());
            a.setInicioClase(bloque.getInicio());
            a.setFinClase(bloque.getFin());
        }
        aplicarCorreccion(a, r.estado(), r.observacion());
        return toResponse(asistenciaRepository.save(a));
    }

    private BloqueHorario validarBloque(AsistenciaRequest request, Matricula matricula, Authentication auth) {
        BloqueHorario bloque = bloquesHorario.findByIdAndAsignacion_Aula_Id(
                request.bloqueHorarioId(), matricula.getAula().getId())
                .orElseThrow(() -> new BusinessException("La clase no pertenece al aula de la matrícula"));
        if (request.fecha().getDayOfWeek().getValue() != bloque.getDia()) {
            throw new BusinessException("La clase no está programada para la fecha elegida");
        }

        if (!esAdminODirector(auth)
                && !bloque.getAsignacion().getDocente().getUsuario().getCorreo().equalsIgnoreCase(auth.getName())) {
            throw new BusinessException("Solo el docente asignado puede pasar asistencia en esta clase", HttpStatus.FORBIDDEN);
        }
        return bloque;
    }

    @Transactional
    public AsistenciaResponse corregir(Long id, AsistenciaUpdateRequest request, Authentication auth) {
        Asistencia asistencia = buscarParaActualizar(id);
        verificarAula(asistencia.getMatricula(), auth);
        aplicarCorreccion(asistencia, request.estado(), request.observacion());
        return toResponse(asistencia);
    }

    private void aplicarCorreccion(Asistencia asistencia, EstadoAsistencia estado, String observacion) {
        if (asistencia.getEstadoJustificacion() == EstadoJustificacion.PENDIENTE && asistencia.getEstado() != estado) {
            throw new BusinessException("Revise la justificación pendiente antes de cambiar el estado de la falta",
                    HttpStatus.CONFLICT);
        }
        asistencia.setEstado(estado);
        asistencia.setObservacion(observacion);
    }

    @Transactional
    public AsistenciaResponse solicitarJustificacion(Long id, String motivo, Authentication auth) {
        Asistencia asistencia = buscarParaActualizar(id);
        alumnoService.verificarVinculoApoderado(asistencia.getMatricula().getAlumno().getId(), auth.getName());
        if (asistencia.getEstado() != EstadoAsistencia.FALTA || asistencia.getEstadoJustificacion() != null) {
            throw new BusinessException("Esta falta ya tiene una solicitud o no admite justificación", HttpStatus.CONFLICT);
        }
        asistencia.setMotivoJustificacion(motivo.strip());
        asistencia.setEstadoJustificacion(EstadoJustificacion.PENDIENTE);
        return toResponse(asistencia);
    }

    @Transactional
    public AsistenciaResponse revisarJustificacion(Long id, boolean aceptada, Authentication auth) {
        Asistencia asistencia = buscarParaActualizar(id);
        verificarAula(asistencia.getMatricula(), auth);
        if (asistencia.getEstadoJustificacion() != EstadoJustificacion.PENDIENTE) {
            throw new BusinessException("La justificación ya fue revisada o no existe", HttpStatus.CONFLICT);
        }
        asistencia.setEstadoJustificacion(aceptada ? EstadoJustificacion.ACEPTADA : EstadoJustificacion.RECHAZADA);
        if (aceptada) {
            asistencia.setEstado(EstadoAsistencia.JUSTIFICADA);
        }
        return toResponse(asistencia);
    }

    private Asistencia buscarParaActualizar(Long id) {
        return asistenciaRepository.buscarParaActualizar(id)
                .orElseThrow(() -> new ResourceNotFoundException("Asistencia", id));
    }

    private void verificarAula(Matricula matricula, Authentication auth) {
        if (!esAdminODirector(auth)) {
            Docente docente = docenteRepository.findByUsuario_Correo(auth.getName())
                    .orElseThrow(() -> new BusinessException("Su cuenta no está vinculada a un docente", HttpStatus.FORBIDDEN));
            if (!asignacionRepository.existsByDocente_IdAndAula_Id(docente.getId(), matricula.getAula().getId())) {
                throw new BusinessException("No tiene cursos asignados en el aula de este alumno", HttpStatus.FORBIDDEN);
            }
        }
    }

    private boolean esAdminODirector(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(autoridad -> autoridad.getAuthority().equals("ROLE_ADMIN")
                        || autoridad.getAuthority().equals("ROLE_DIRECTOR"));
    }

    public List<AsistenciaResponse> listar(LocalDate fecha, Long aulaId, Long bloqueHorarioId) {
        return asistenciaRepository.buscarPorFechaYAula(fecha, aulaId, bloqueHorarioId == null ? 0L : bloqueHorarioId)
                .stream().map(this::toResponse).toList();
    }

    public List<AsistenciaResponse> listarPorMatricula(Long matriculaId, Authentication auth) {
        alumnoService.verificarAcceso(matriculaService.buscar(matriculaId).getAlumno().getId(), auth);
        return asistenciaRepository.findByMatricula_IdOrderByFechaDescInicioClaseAsc(matriculaId).stream().map(this::toResponse).toList();
    }

    public List<AsistenciaResponse> listarPorAlumno(Long alumnoId) {
        return asistenciaRepository.buscarPorAlumno(alumnoId).stream().map(this::toResponse).toList();
    }

    private AsistenciaResponse toResponse(Asistencia a) {
        Matricula m = a.getMatricula();
        return new AsistenciaResponse(a.getId(), m.getId(), m.getAlumno().getCodigoAlumno(),
                m.getAlumno().getNombres() + " " + m.getAlumno().getApellidos(),
                a.getFecha(), a.getBloqueHorarioId() == 0 ? null : a.getBloqueHorarioId(),
                a.getCursoClase(), a.getInicioClase(), a.getFinClase(), a.getEstado(), a.getObservacion(),
                a.getMotivoJustificacion(), a.getEstadoJustificacion());
    }
}
