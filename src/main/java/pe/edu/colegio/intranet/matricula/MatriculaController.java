package pe.edu.colegio.intranet.matricula;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import pe.edu.colegio.intranet.matricula.dto.MatriculaDtos.MatriculaRequest;
import pe.edu.colegio.intranet.matricula.dto.MatriculaDtos.MatriculaResponse;
import pe.edu.colegio.intranet.security.Acceso;

@RestController
@RequestMapping("/api/v1/matriculas")
public class MatriculaController {

    private final MatriculaService matriculaService;

    public MatriculaController(MatriculaService matriculaService) {
        this.matriculaService = matriculaService;
    }

    /** Ejemplo: GET /api/v1/matriculas?anio=2026&grado=1 */
    @GetMapping
    @PreAuthorize(Acceso.TODOS)
    public List<MatriculaResponse> listar(@RequestParam(required = false) Integer anio,
                                          @RequestParam(required = false) Integer grado) {
        return matriculaService.listar(anio, grado);
    }

    /** Matrículas de los hijos del apoderado autenticado: GET /api/v1/matriculas/mis-matriculas */
    @GetMapping("/mis-matriculas")
    @PreAuthorize(Acceso.APODERADO)
    public List<MatriculaResponse> misMatriculas(Authentication auth) {
        return matriculaService.misMatriculas(auth.getName());
    }

    @PostMapping
    @PreAuthorize(Acceso.ADMIN)
    public ResponseEntity<MatriculaResponse> matricular(@Valid @RequestBody MatriculaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(matriculaService.matricular(request));
    }
}
