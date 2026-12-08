package pe.edu.colegio.intranet.asistencia;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import pe.edu.colegio.intranet.alumno.AlumnoService;
import pe.edu.colegio.intranet.asistencia.dto.AsistenciaDtos.AsistenciaRequest;
import pe.edu.colegio.intranet.asistencia.dto.AsistenciaDtos.AsistenciaResponse;
import pe.edu.colegio.intranet.asistencia.dto.AsistenciaDtos.AsistenciaUpdateRequest;
import pe.edu.colegio.intranet.asistencia.dto.AsistenciaDtos.JustificacionRequest;
import pe.edu.colegio.intranet.asistencia.dto.AsistenciaDtos.RevisionJustificacionRequest;
import pe.edu.colegio.intranet.security.Acceso;

@RestController
@RequestMapping("/api/v1/asistencias")
public class AsistenciaController {

    private final AsistenciaService asistenciaService;
    private final AlumnoService alumnoService;

    public AsistenciaController(AsistenciaService asistenciaService, AlumnoService alumnoService) {
        this.asistenciaService = asistenciaService;
        this.alumnoService = alumnoService;
    }

    @PostMapping
    @PreAuthorize(Acceso.PERSONAL)
    public ResponseEntity<AsistenciaResponse> registrar(@Valid @RequestBody AsistenciaRequest request,
                                                        Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(asistenciaService.registrar(request, auth));
    }

    @PatchMapping("/{id}")
    @PreAuthorize(Acceso.ADMIN_DOCENTE)
    public AsistenciaResponse corregir(@PathVariable Long id,
            @Valid @RequestBody AsistenciaUpdateRequest request, Authentication auth) {
        return asistenciaService.corregir(id, request, auth);
    }

    @PostMapping("/{id}/justificacion")
    @PreAuthorize(Acceso.APODERADO)
    public AsistenciaResponse solicitarJustificacion(@PathVariable Long id,
            @Valid @RequestBody JustificacionRequest request, Authentication auth) {
        return asistenciaService.solicitarJustificacion(id, request.motivo(), auth);
    }

    @PatchMapping("/{id}/justificacion")
    @PreAuthorize(Acceso.PERSONAL)
    public AsistenciaResponse revisarJustificacion(@PathVariable Long id,
            @Valid @RequestBody RevisionJustificacionRequest request, Authentication auth) {
        return asistenciaService.revisarJustificacion(id, request.aceptada(), auth);
    }

    /** Ejemplo: GET /api/v1/asistencias?fecha=2026-04-06&aulaId=1 */
    @GetMapping
    @PreAuthorize(Acceso.PERSONAL)
    public List<AsistenciaResponse> listar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam Long aulaId, @RequestParam(required = false) Long bloqueHorarioId) {
        return asistenciaService.listar(fecha, aulaId, bloqueHorarioId);
    }

    /** Historial de asistencia de una matrícula: GET /api/v1/asistencias/matricula/1 */
    @GetMapping("/matricula/{matriculaId}")
    @PreAuthorize(Acceso.TODOS)
    public List<AsistenciaResponse> listarPorMatricula(@PathVariable Long matriculaId, Authentication auth) {
        return asistenciaService.listarPorMatricula(matriculaId, auth);
    }

    /** Historial de asistencia de un estudiante (validando vínculo si es apoderado): GET /api/v1/asistencias/alumno/1 */
    @GetMapping("/alumno/{alumnoId}")
    @PreAuthorize(Acceso.TODOS)
    public List<AsistenciaResponse> listarPorAlumno(@PathVariable Long alumnoId, Authentication auth) {
        alumnoService.buscar(alumnoId);
        alumnoService.verificarAcceso(alumnoId, auth);
        return asistenciaService.listarPorAlumno(alumnoId);
    }
}
