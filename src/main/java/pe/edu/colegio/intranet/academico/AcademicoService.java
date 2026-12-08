package pe.edu.colegio.intranet.academico;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.colegio.intranet.academico.dto.AcademicoDtos.*;
import pe.edu.colegio.intranet.docente.Docente;
import pe.edu.colegio.intranet.docente.DocenteRepository;
import pe.edu.colegio.intranet.shared.exception.BusinessException;
import pe.edu.colegio.intranet.shared.exception.ResourceNotFoundException;

@Service
@Transactional(readOnly = true)
public class AcademicoService {

    private final AnioLectivoRepository anioRepository;
    private final GradoRepository gradoRepository;
    private final AulaRepository aulaRepository;
    private final CursoRepository cursoRepository;
    private final AsignacionDocenteRepository asignacionRepository;
    private final DocenteRepository docenteRepository;

    public AcademicoService(AnioLectivoRepository anioRepository, GradoRepository gradoRepository,
                            AulaRepository aulaRepository, CursoRepository cursoRepository,
                            AsignacionDocenteRepository asignacionRepository, DocenteRepository docenteRepository) {
        this.anioRepository = anioRepository;
        this.gradoRepository = gradoRepository;
        this.aulaRepository = aulaRepository;
        this.cursoRepository = cursoRepository;
        this.asignacionRepository = asignacionRepository;
        this.docenteRepository = docenteRepository;
    }

    // ---------------- Años lectivos ----------------
    public List<AnioLectivoResponse> listarAnios() {
        return anioRepository.findAllByOrderByAnioDesc().stream().map(this::toResponse).toList();
    }

    @Transactional
    public AnioLectivoResponse crearAnio(AnioLectivoRequest r) {
        if (anioRepository.existsByAnio(r.anio())) {
            throw new BusinessException("Ya existe el año lectivo " + r.anio(), HttpStatus.CONFLICT);
        }
        if (r.fechaFin().isBefore(r.fechaInicio())) {
            throw new BusinessException("La fecha de fin no puede ser anterior a la fecha de inicio");
        }
        if (r.activo()) {
            anioRepository.findAll().forEach(otro -> otro.setActivo(false));
        }
        AnioLectivo a = new AnioLectivo();
        a.setAnio(r.anio());
        a.setFechaInicio(r.fechaInicio());
        a.setFechaFin(r.fechaFin());
        a.setActivo(r.activo());
        return toResponse(anioRepository.save(a));
    }

    // ---------------- Grados ----------------
    public List<GradoResponse> listarGrados() {
        return gradoRepository.findAllByOrderByNivelAsc().stream()
                .map(g -> new GradoResponse(g.getId(), g.getNombre(), g.getNivel()))
                .toList();
    }

    // ---------------- Aulas ----------------
    public List<AulaResponse> listarAulas(Integer anio, Integer grado) {
        return aulaRepository.filtrar(anio, grado).stream().map(this::toResponse).toList();
    }

    @Transactional
    public AulaResponse crearAula(AulaRequest r) {
        Grado grado = gradoRepository.findById(r.gradoId())
                .orElseThrow(() -> new ResourceNotFoundException("Grado", r.gradoId()));
        AnioLectivo anio = anioRepository.findById(r.anioLectivoId())
                .orElseThrow(() -> new ResourceNotFoundException("Año lectivo", r.anioLectivoId()));
        String seccion = r.seccion().trim().toUpperCase();
        if (aulaRepository.existsByGrado_IdAndAnioLectivo_IdAndSeccion(grado.getId(), anio.getId(), seccion)) {
            throw new BusinessException("Ya existe esa sección para el grado y año lectivo indicados", HttpStatus.CONFLICT);
        }
        Aula aula = new Aula();
        aula.setGrado(grado);
        aula.setAnioLectivo(anio);
        aula.setSeccion(seccion);
        aula.setCapacidad(r.capacidad());
        return toResponse(aulaRepository.save(aula));
    }

    // ---------------- Cursos ----------------
    public List<CursoResponse> listarCursos() {
        return cursoRepository.findAllByOrderByNombreAsc().stream()
                .map(c -> new CursoResponse(c.getId(), c.getCodigo(), c.getNombre()))
                .toList();
    }

    @Transactional
    public CursoResponse crearCurso(CursoRequest r) {
        String codigo = r.codigo().trim().toUpperCase();
        if (cursoRepository.existsByCodigo(codigo)) {
            throw new BusinessException("Ya existe un curso con ese código", HttpStatus.CONFLICT);
        }
        Curso c = new Curso();
        c.setCodigo(codigo);
        c.setNombre(r.nombre().trim());
        c = cursoRepository.save(c);
        return new CursoResponse(c.getId(), c.getCodigo(), c.getNombre());
    }

    // ---------------- Asignaciones docentes ----------------
    public List<AsignacionResponse> listarAsignaciones(Long aulaId) {
        List<AsignacionDocente> lista = (aulaId == null)
                ? asignacionRepository.findAll()
                : asignacionRepository.findByAula_Id(aulaId);
        return lista.stream().map(this::toResponse).toList();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AsignacionResponse crearAsignacion(AsignacionRequest r) {
        Docente docente = docenteRepository.findById(r.docenteId())
                .orElseThrow(() -> new ResourceNotFoundException("Docente", r.docenteId()));
        Curso curso = cursoRepository.findById(r.cursoId())
                .orElseThrow(() -> new ResourceNotFoundException("Curso", r.cursoId()));
        Aula aula = aulaRepository.bloquearPorId(r.aulaId())
                .orElseThrow(() -> new ResourceNotFoundException("Aula", r.aulaId()));
        if (asignacionRepository.existsByCurso_IdAndAula_Id(curso.getId(), aula.getId())) {
            throw new BusinessException("Este curso ya está asignado a esta sección", HttpStatus.CONFLICT);
        }
        AsignacionDocente a = new AsignacionDocente();
        a.setDocente(docente);
        a.setCurso(curso);
        a.setAula(aula);
        return toResponse(asignacionRepository.save(a));
    }

    // ---------------- Mapeos ----------------
    private AnioLectivoResponse toResponse(AnioLectivo a) {
        return new AnioLectivoResponse(a.getId(), a.getAnio(), a.getFechaInicio(), a.getFechaFin(), a.isActivo());
    }

    private AulaResponse toResponse(Aula a) {
        return new AulaResponse(a.getId(), a.getGrado().getId(), a.getGrado().getNombre(), a.getGrado().getNivel(),
                a.getAnioLectivo().getId(), a.getAnioLectivo().getAnio(), a.getSeccion(), a.getCapacidad());
    }

    private AsignacionResponse toResponse(AsignacionDocente a) {
        Docente d = a.getDocente();
        return new AsignacionResponse(a.getId(), d.getId(),
                d.getUsuario().getNombres() + " " + d.getUsuario().getApellidos(),
                a.getCurso().getId(), a.getCurso().getNombre(),
                a.getAula().getId(), a.getAula().getGrado().getNombre() + " " + a.getAula().getSeccion());
    }
}
