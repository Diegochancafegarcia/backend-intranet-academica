package pe.edu.colegio.intranet.academico;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import pe.edu.colegio.intranet.academico.dto.AcademicoDtos.*;
import pe.edu.colegio.intranet.security.Acceso;

/** Organización académica: años lectivos, grados, aulas, cursos y asignaciones docentes. */
@RestController
@RequestMapping("/api/v1")
public class AcademicoController {

    private final AcademicoService academicoService;

    public AcademicoController(AcademicoService academicoService) {
        this.academicoService = academicoService;
    }

    // ---- Años lectivos ----
    @GetMapping("/anios-lectivos")
    @PreAuthorize(Acceso.TODOS)
    public List<AnioLectivoResponse> listarAnios() {
        return academicoService.listarAnios();
    }

    @PostMapping("/anios-lectivos")
    @PreAuthorize(Acceso.ADMIN)
    public ResponseEntity<AnioLectivoResponse> crearAnio(@Valid @RequestBody AnioLectivoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicoService.crearAnio(request));
    }

    // ---- Grados ----
    @GetMapping("/grados")
    @PreAuthorize(Acceso.TODOS)
    public List<GradoResponse> listarGrados() {
        return academicoService.listarGrados();
    }

    // ---- Aulas ----
    @GetMapping("/aulas")
    @PreAuthorize(Acceso.TODOS)
    public List<AulaResponse> listarAulas(@RequestParam(required = false) Integer anio,
                                          @RequestParam(required = false) Integer grado) {
        return academicoService.listarAulas(anio, grado);
    }

    @PostMapping("/aulas")
    @PreAuthorize(Acceso.ADMIN)
    public ResponseEntity<AulaResponse> crearAula(@Valid @RequestBody AulaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicoService.crearAula(request));
    }

    // ---- Cursos ----
    @GetMapping("/cursos")
    @PreAuthorize(Acceso.TODOS)
    public List<CursoResponse> listarCursos() {
        return academicoService.listarCursos();
    }

    @PostMapping("/cursos")
    @PreAuthorize(Acceso.ADMIN)
    public ResponseEntity<CursoResponse> crearCurso(@Valid @RequestBody CursoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicoService.crearCurso(request));
    }

    // ---- Asignaciones docentes ----
    @GetMapping("/asignaciones-docentes")
    @PreAuthorize(Acceso.TODOS)
    public List<AsignacionResponse> listarAsignaciones(@RequestParam(required = false) Long aulaId) {
        return academicoService.listarAsignaciones(aulaId);
    }

    @PostMapping("/asignaciones-docentes")
    @PreAuthorize(Acceso.ADMIN)
    public ResponseEntity<AsignacionResponse> crearAsignacion(@Valid @RequestBody AsignacionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicoService.crearAsignacion(request));
    }
}
