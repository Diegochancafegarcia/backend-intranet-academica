package pe.edu.colegio.intranet.calificacion;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import pe.edu.colegio.intranet.calificacion.dto.CalificacionDtos.CalificacionRequest;
import pe.edu.colegio.intranet.calificacion.dto.CalificacionDtos.CalificacionResponse;
import pe.edu.colegio.intranet.calificacion.dto.CalificacionDtos.CalificacionUpdateRequest;
import pe.edu.colegio.intranet.security.Acceso;

@RestController
@RequestMapping("/api/v1")
public class CalificacionController {

    private final CalificacionService calificacionService;

    public CalificacionController(CalificacionService calificacionService) {
        this.calificacionService = calificacionService;
    }

    @PostMapping("/calificaciones")
    @PreAuthorize(Acceso.ADMIN_DOCENTE)
    public ResponseEntity<CalificacionResponse> registrar(@Valid @RequestBody CalificacionRequest request,
                                                          Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(calificacionService.registrar(request, auth));
    }

    @PutMapping("/calificaciones/{id}")
    @PreAuthorize(Acceso.ADMIN_DOCENTE)
    public CalificacionResponse actualizar(@PathVariable Long id,
                                           @Valid @RequestBody CalificacionUpdateRequest request,
                                           Authentication auth) {
        return calificacionService.actualizar(id, request, auth);
    }

    @GetMapping("/alumnos/{id}/calificaciones")
    @PreAuthorize(Acceso.TODOS)
    public List<CalificacionResponse> listarPorAlumno(@PathVariable Long id, Authentication auth) {
        return calificacionService.listarPorAlumno(id, auth);
    }
}
