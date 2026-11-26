package pe.edu.colegio.intranet.alumno;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import pe.edu.colegio.intranet.alumno.dto.AlumnoDtos.AlumnoRequest;
import pe.edu.colegio.intranet.alumno.dto.AlumnoDtos.AlumnoResponse;
import pe.edu.colegio.intranet.alumno.dto.AlumnoDtos.VincularApoderadoRequest;
import pe.edu.colegio.intranet.security.Acceso;

@RestController
@RequestMapping("/api/v1/alumnos")
public class AlumnoController {

    private final AlumnoService alumnoService;

    public AlumnoController(AlumnoService alumnoService) {
        this.alumnoService = alumnoService;
    }

    @GetMapping
    @PreAuthorize(Acceso.PERSONAL)
    public List<AlumnoResponse> listar() {
        return alumnoService.listar();
    }

    /** Alumnos vinculados al apoderado autenticado. */
    @GetMapping("/mis-alumnos")
    @PreAuthorize(Acceso.APODERADO)
    public List<AlumnoResponse> misAlumnos(Authentication auth) {
        return alumnoService.misAlumnos(auth.getName());
    }

    @GetMapping("/{id}")
    @PreAuthorize(Acceso.TODOS)
    public AlumnoResponse obtener(@PathVariable Long id, Authentication auth) {
        return alumnoService.obtener(id, auth);
    }

    @PostMapping
    @PreAuthorize(Acceso.ADMIN)
    public ResponseEntity<AlumnoResponse> crear(@Valid @RequestBody AlumnoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(alumnoService.crear(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize(Acceso.ADMIN)
    public AlumnoResponse actualizar(@PathVariable Long id, @Valid @RequestBody AlumnoRequest request) {
        return alumnoService.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(Acceso.ADMIN)
    public AlumnoResponse retirar(@PathVariable Long id) {
        return alumnoService.retirar(id);
    }

    @PostMapping("/{id}/apoderados")
    @PreAuthorize(Acceso.ADMIN)
    public ResponseEntity<AlumnoResponse> vincularApoderado(@PathVariable Long id,
                                                            @Valid @RequestBody VincularApoderadoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(alumnoService.vincularApoderado(id, request));
    }
}
