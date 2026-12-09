package pe.edu.colegio.intranet.academico;

import java.time.LocalTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.colegio.intranet.academico.dto.HorarioDtos.BloqueRequest;
import pe.edu.colegio.intranet.academico.dto.HorarioDtos.BloqueResponse;
import pe.edu.colegio.intranet.academico.dto.HorarioDtos.PausaHorario;
import pe.edu.colegio.intranet.academico.dto.HorarioDtos.TramoOcupado;
import pe.edu.colegio.intranet.alumno.AlumnoService;
import pe.edu.colegio.intranet.docente.DocenteRepository;
import pe.edu.colegio.intranet.matricula.EstadoMatricula;
import pe.edu.colegio.intranet.matricula.MatriculaRepository;
import pe.edu.colegio.intranet.shared.exception.BusinessException;
import pe.edu.colegio.intranet.shared.exception.ResourceNotFoundException;

@Service
@Transactional(readOnly = true)
public class HorarioService {
    private static final List<PausaHorario> PAUSAS = List.of(
            new PausaHorario("Lonchera", LocalTime.of(9, 30), LocalTime.of(9, 40)),
            new PausaHorario("Recreo", LocalTime.of(9, 40), LocalTime.of(9, 50)));

    private final BloqueHorarioRepository bloques;
    private final AulaRepository aulas;
    private final AsignacionDocenteRepository asignaciones;
    private final DocenteRepository docentes;
    private final MatriculaRepository matriculas;
    private final AlumnoService alumnos;

    public HorarioService(BloqueHorarioRepository bloques, AulaRepository aulas,
                          AsignacionDocenteRepository asignaciones, DocenteRepository docentes,
                          MatriculaRepository matriculas, AlumnoService alumnos) {
        this.bloques = bloques;
        this.aulas = aulas;
        this.asignaciones = asignaciones;
        this.docentes = docentes;
        this.matriculas = matriculas;
        this.alumnos = alumnos;
    }

    public List<BloqueResponse> listar(Long aulaId) {
        return bloques.findByAsignacion_Aula_IdOrderByDiaAscInicioAsc(aulaId)
                .stream().map(this::respuesta).toList();
    }

    public List<PausaHorario> pausas() {
        return PAUSAS;
    }

    public List<BloqueResponse> listarPorAlumno(Long alumnoId, Authentication auth) {
        alumnos.buscar(alumnoId);
        alumnos.verificarAcceso(alumnoId, auth);
        return matriculas
                .findFirstByAlumno_IdAndEstadoOrderByAula_AnioLectivo_ActivoDescAula_AnioLectivo_AnioDescIdDesc(
                        alumnoId, EstadoMatricula.ACTIVA)
                .map(matricula -> listar(matricula.getAula().getId()))
                .orElseGet(List::of);
    }

    public List<BloqueResponse> listarPorDocente(Authentication auth) {
        Long docenteId = docentes.findByUsuario_Correo(auth.getName())
                .map(docente -> docente.getId())
                .orElseThrow(() -> new BusinessException("No se encontró el perfil del docente autenticado"));
        return bloques.findByAsignacion_Docente_IdOrderByDiaAscInicioAsc(docenteId)
                .stream().map(this::respuesta).toList();
    }

    public List<TramoOcupado> consultarOcupados(Long aulaId, Long asignacionId, int dia, Long excluirId) {
        if (dia < 1 || dia > 5) {
            throw new BusinessException("Selecciona un día de lunes a viernes");
        }
        return ocupados(buscarAsignacion(aulaId, asignacionId), dia, excluirId)
                .stream().map(bloque -> new TramoOcupado(bloque.getInicio(), bloque.getFin())).toList();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BloqueResponse guardar(Long aulaId, Long id, BloqueRequest request) {
        bloquearAula(aulaId);
        BloqueHorario bloque = id == null ? new BloqueHorario() : buscarBloque(aulaId, id);
        AsignacionDocente asignacion = buscarAsignacion(aulaId, request.asignacionId());
        LocalTime inicio = request.inicio();
        LocalTime fin = request.fin();
        if (!inicio.isBefore(fin) || inicio.getSecond() != 0 || fin.getSecond() != 0
                || inicio.getNano() != 0 || fin.getNano() != 0) {
            throw new BusinessException("Ingresa horas en minutos y una hora de fin posterior al inicio");
        }
        for (PausaHorario pausa : PAUSAS) {
            if (pausa.inicio().isBefore(fin) && pausa.fin().isAfter(inicio)) {
                throw new BusinessException("La clase coincide con la pausa de " + pausa.nombre(),
                        HttpStatus.CONFLICT);
            }
        }
        Long docenteId = asignacion.getDocente().getId();
        docentes.bloquearPorId(docenteId).orElseThrow(() -> new ResourceNotFoundException("Docente", docenteId));
        if (ocupados(asignacion, request.dia(), id).stream()
                .anyMatch(otro -> otro.getInicio().isBefore(fin) && otro.getFin().isAfter(inicio))) {
            throw new BusinessException("La sección o el docente ya tiene una clase que coincide con ese horario",
                    HttpStatus.CONFLICT);
        }

        bloque.setAsignacion(asignacion);
        bloque.setDia(request.dia());
        bloque.setInicio(inicio);
        bloque.setFin(fin);
        return respuesta(bloques.save(bloque));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void eliminar(Long aulaId, Long id) {
        bloquearAula(aulaId);
        bloques.delete(buscarBloque(aulaId, id));
    }

    private AsignacionDocente buscarAsignacion(Long aulaId, Long asignacionId) {
        return asignaciones.findById(asignacionId)
                .filter(valor -> valor.getAula().getId().equals(aulaId))
                .orElseThrow(() -> new BusinessException("Selecciona un curso y docente asignados a esta sección"));
    }

    private List<BloqueHorario> ocupados(AsignacionDocente asignacion, int dia, Long excluirId) {
        Aula aula = asignacion.getAula();
        return bloques.buscarOcupados(excluirId, dia, aula.getId(), asignacion.getDocente().getId(),
                aula.getAnioLectivo().getId());
    }

    private Aula bloquearAula(Long id) {
        return aulas.bloquearPorId(id).orElseThrow(() -> new ResourceNotFoundException("Aula", id));
    }

    private BloqueHorario buscarBloque(Long aulaId, Long id) {
        return bloques.findByIdAndAsignacion_Aula_Id(id, aulaId)
                .orElseThrow(() -> new ResourceNotFoundException("Bloque de horario", id));
    }

    private BloqueResponse respuesta(BloqueHorario bloque) {
        AsignacionDocente asignacion = bloque.getAsignacion();
        var usuario = asignacion.getDocente().getUsuario();
        return new BloqueResponse(bloque.getId(), asignacion.getId(), bloque.getDia(), bloque.getInicio(),
                bloque.getFin(), asignacion.getCurso().getId(), asignacion.getDocente().getId(),
                asignacion.getCurso().getNombre(), usuario.getNombres() + " " + usuario.getApellidos(),
                asignacion.getAula().getGrado().getNombre() + " \"" + asignacion.getAula().getSeccion() + "\"");
    }
}
