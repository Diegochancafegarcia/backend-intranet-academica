package pe.edu.colegio.intranet.calificacion;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.colegio.intranet.academico.AsignacionDocenteRepository;
import pe.edu.colegio.intranet.academico.Curso;
import pe.edu.colegio.intranet.academico.CursoRepository;
import pe.edu.colegio.intranet.alumno.AlumnoService;
import pe.edu.colegio.intranet.calificacion.dto.CalificacionDtos.CalificacionRequest;
import pe.edu.colegio.intranet.calificacion.dto.CalificacionDtos.CalificacionResponse;
import pe.edu.colegio.intranet.calificacion.dto.CalificacionDtos.CalificacionUpdateRequest;
import pe.edu.colegio.intranet.docente.Docente;
import pe.edu.colegio.intranet.docente.DocenteRepository;
import pe.edu.colegio.intranet.matricula.EstadoMatricula;
import pe.edu.colegio.intranet.matricula.Matricula;
import pe.edu.colegio.intranet.matricula.MatriculaService;
import pe.edu.colegio.intranet.shared.exception.BusinessException;
import pe.edu.colegio.intranet.shared.exception.ResourceNotFoundException;

@Service
@Transactional(readOnly = true)
public class CalificacionService {

    private final CalificacionRepository calificacionRepository;
    private final MatriculaService matriculaService;
    private final CursoRepository cursoRepository;
    private final DocenteRepository docenteRepository;
    private final AsignacionDocenteRepository asignacionRepository;
    private final AlumnoService alumnoService;
    private final JdbcTemplate jdbc;

    public CalificacionService(CalificacionRepository calificacionRepository, MatriculaService matriculaService,
                               CursoRepository cursoRepository, DocenteRepository docenteRepository,
                               AsignacionDocenteRepository asignacionRepository, AlumnoService alumnoService,
                               JdbcTemplate jdbc) {
        this.calificacionRepository = calificacionRepository;
        this.matriculaService = matriculaService;
        this.cursoRepository = cursoRepository;
        this.docenteRepository = docenteRepository;
        this.asignacionRepository = asignacionRepository;
        this.alumnoService = alumnoService;
        this.jdbc = jdbc;
    }

    /** Un docente solo puede calificar los cursos que tiene asignados en el aula del alumno. */
    @Transactional
    public CalificacionResponse registrar(CalificacionRequest r, Authentication auth) {
        Docente docente = docenteParaRegistro(r, auth);
        bloquearMatricula(r.matriculaId());
        Matricula matricula = matriculaService.buscar(r.matriculaId());
        Curso curso = cursoRepository.findById(r.cursoId())
                .orElseThrow(() -> new ResourceNotFoundException("Curso", r.cursoId()));

        if (matricula.getEstado() != EstadoMatricula.ACTIVA) {
            throw new BusinessException("La matrícula no está activa");
        }
        if (!asignacionRepository.existsByDocente_IdAndCurso_IdAndAula_Id(
                docente.getId(), curso.getId(), matricula.getAula().getId())) {
            throw new BusinessException("No tiene asignado este curso en el aula del alumno", HttpStatus.FORBIDDEN);
        }
        if (calificacionRepository.existsByMatricula_IdAndCurso_IdAndPeriodo(
                matricula.getId(), curso.getId(), r.periodo())) {
            throw new BusinessException("Ya existe una nota para ese curso y periodo; use la actualización", HttpStatus.CONFLICT);
        }

        Calificacion c = new Calificacion();
        c.setMatricula(matricula);
        c.setCurso(curso);
        c.setDocente(docente);
        c.setPeriodo(r.periodo());
        c.setNota(r.nota());
        c.setObservacion(r.observacion());
        return toResponse(calificacionRepository.save(c));
    }

    @Transactional
    public CalificacionResponse actualizar(Long id, CalificacionUpdateRequest r, Authentication auth) {
        var matriculas = jdbc.queryForList("SELECT matricula_id FROM calificaciones WHERE id=?", Long.class, id);
        if (!matriculas.isEmpty()) bloquearMatricula(matriculas.get(0));
        Calificacion c = calificacionRepository.buscarParaActualizar(id)
                .orElseThrow(() -> new ResourceNotFoundException("Calificación", id));
        if (!esAdmin(auth) && !c.getDocente().getId().equals(docenteDe(auth).getId())) {
            throw new BusinessException("Solo el docente que registró la nota puede modificarla", HttpStatus.FORBIDDEN);
        }
        boolean calculada = !jdbc.queryForList("""
                SELECT calificacion_id FROM calificaciones_calculadas WHERE calificacion_id=? FOR UPDATE
                """, Long.class, id).isEmpty();
        if (calculada && c.getNota().compareTo(r.nota()) != 0) {
            throw new BusinessException("Esta nota se calcula en la planilla de evaluaciones. Corrija la evaluación correspondiente.");
        }
        c.setNota(r.nota());
        c.setObservacion(r.observacion());
        return toResponse(c);
    }

    private void bloquearMatricula(Long matriculaId) {
        jdbc.queryForList("SELECT id FROM matriculas WHERE id=? FOR UPDATE", Long.class, matriculaId);
    }

    public List<CalificacionResponse> listarPorAlumno(Long alumnoId, Authentication auth) {
        alumnoService.buscar(alumnoId);
        alumnoService.verificarAcceso(alumnoId, auth);
        return calificacionRepository.buscarPorAlumno(alumnoId).stream().map(this::toResponse).toList();
    }

    private Docente docenteParaRegistro(CalificacionRequest request, Authentication auth) {
        if (!esAdmin(auth)) {
            return docenteDe(auth);
        }
        if (request.docenteId() == null) {
            throw new BusinessException("Seleccione un docente asignado al curso y al aula");
        }
        return docenteRepository.findById(request.docenteId())
                .orElseThrow(() -> new ResourceNotFoundException("Docente", request.docenteId()));
    }

    private boolean esAdmin(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(rol -> "ROLE_ADMIN".equals(rol.getAuthority()));
    }

    private Docente docenteDe(Authentication auth) {
        return docenteRepository.findByUsuario_Correo(auth.getName())
                .orElseThrow(() -> new BusinessException("Su cuenta no está vinculada a un docente", HttpStatus.FORBIDDEN));
    }

    private CalificacionResponse toResponse(Calificacion c) {
        Matricula m = c.getMatricula();
        return new CalificacionResponse(c.getId(), m.getId(), m.getAlumno().getId(), m.getAlumno().getCodigoAlumno(),
                c.getCurso().getId(), c.getCurso().getNombre(), c.getPeriodo(), c.getNota(), c.getObservacion(),
                c.getDocente().getUsuario().getNombres() + " " + c.getDocente().getUsuario().getApellidos());
    }
}
