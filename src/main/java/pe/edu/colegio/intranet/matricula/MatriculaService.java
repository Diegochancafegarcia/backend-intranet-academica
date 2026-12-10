package pe.edu.colegio.intranet.matricula;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.colegio.intranet.academico.Aula;
import pe.edu.colegio.intranet.academico.AulaRepository;
import pe.edu.colegio.intranet.alumno.Alumno;
import pe.edu.colegio.intranet.alumno.AlumnoRepository;
import pe.edu.colegio.intranet.alumno.EstadoAlumno;
import pe.edu.colegio.intranet.matricula.dto.MatriculaDtos.MatriculaRequest;
import pe.edu.colegio.intranet.matricula.dto.MatriculaDtos.MatriculaResponse;
import pe.edu.colegio.intranet.shared.exception.BusinessException;
import pe.edu.colegio.intranet.shared.exception.ResourceNotFoundException;

@Service
@Transactional(readOnly = true)
public class MatriculaService {

    private final MatriculaRepository matriculaRepository;
    private final AlumnoRepository alumnoRepository;
    private final AulaRepository aulaRepository;

    public MatriculaService(MatriculaRepository matriculaRepository, AlumnoRepository alumnoRepository,
                            AulaRepository aulaRepository) {
        this.matriculaRepository = matriculaRepository;
        this.alumnoRepository = alumnoRepository;
        this.aulaRepository = aulaRepository;
    }

    public List<MatriculaResponse> listar(Integer anio, Integer grado) {
        return matriculaRepository.filtrar(anio, grado).stream().map(this::toResponse).toList();
    }

    /** Matrículas de los hijos/representados del apoderado autenticado. */
    public List<MatriculaResponse> misMatriculas(String correoApoderado) {
        return matriculaRepository.findByApoderadoCorreo(correoApoderado).stream()
                .filter(m -> m.getEstado() == EstadoMatricula.ACTIVA)
                .map(this::toResponse)
                .toList();
    }

    /** Reglas: alumno ACTIVO, una sola matrícula activa por año lectivo y aula con cupo disponible. */
    @Transactional
    public MatriculaResponse matricular(MatriculaRequest r) {
        Alumno alumno = alumnoRepository.findById(r.alumnoId())
                .orElseThrow(() -> new ResourceNotFoundException("Alumno", r.alumnoId()));
        Aula aula = aulaRepository.findById(r.aulaId())
                .orElseThrow(() -> new ResourceNotFoundException("Aula", r.aulaId()));

        if (alumno.getEstado() != EstadoAlumno.ACTIVO) {
            throw new BusinessException("Solo se puede matricular a alumnos con estado ACTIVO");
        }
        if (matriculaRepository.existsByAlumno_IdAndAula_AnioLectivo_IdAndEstado(
                alumno.getId(), aula.getAnioLectivo().getId(), EstadoMatricula.ACTIVA)) {
            throw new BusinessException("El alumno ya tiene una matrícula activa en ese año lectivo", HttpStatus.CONFLICT);
        }
        long ocupados = matriculaRepository.countByAula_IdAndEstado(aula.getId(), EstadoMatricula.ACTIVA);
        if (ocupados >= aula.getCapacidad()) {
            throw new BusinessException("El aula alcanzó su capacidad máxima (" + aula.getCapacidad() + ")", HttpStatus.CONFLICT);
        }

        Matricula m = new Matricula();
        m.setAlumno(alumno);
        m.setAula(aula);
        m.setFechaMatricula(r.fechaMatricula() != null ? r.fechaMatricula() : LocalDate.now());
        m.setEstado(EstadoMatricula.ACTIVA);
        return toResponse(matriculaRepository.save(m));
    }

    public Matricula bloquearParaAsistencia(Long id) {
        return matriculaRepository.bloquearPorId(id)
                .orElseThrow(() -> new ResourceNotFoundException("Matrícula", id));
    }

    public Matricula buscar(Long id) {
        return matriculaRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Matrícula", id));
    }

    private MatriculaResponse toResponse(Matricula m) {
        Alumno a = m.getAlumno();
        Aula aula = m.getAula();
        return new MatriculaResponse(m.getId(), a.getId(), a.getCodigoAlumno(),
                a.getNombres() + " " + a.getApellidos(), aula.getId(), aula.getGrado().getNombre(),
                aula.getSeccion(), aula.getAnioLectivo().getAnio(), m.getFechaMatricula(), m.getEstado());
    }
}
