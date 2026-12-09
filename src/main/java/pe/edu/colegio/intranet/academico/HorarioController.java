package pe.edu.colegio.intranet.academico;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import pe.edu.colegio.intranet.academico.dto.HorarioDtos.BloqueRequest;
import pe.edu.colegio.intranet.academico.dto.HorarioDtos.BloqueResponse;
import pe.edu.colegio.intranet.academico.dto.HorarioDtos.PausaHorario;
import pe.edu.colegio.intranet.academico.dto.HorarioDtos.TramoOcupado;
import pe.edu.colegio.intranet.security.Acceso;

@RestController
@RequestMapping("/api/v1")
public class HorarioController {
    private final HorarioService horario;

    public HorarioController(HorarioService horario) {
        this.horario = horario;
    }

    @GetMapping("/horarios/pausas")
    @PreAuthorize(Acceso.TODOS)
    public List<PausaHorario> consultarPausas() {
        return horario.pausas();
    }

    @GetMapping("/aulas/{aulaId}/horario")
    @PreAuthorize(Acceso.PERSONAL)
    public List<BloqueResponse> listar(@PathVariable Long aulaId) {
        return horario.listar(aulaId);
    }

    @GetMapping("/alumnos/{alumnoId}/horario")
    @PreAuthorize(Acceso.TODOS)
    public List<BloqueResponse> listarPorAlumno(@PathVariable Long alumnoId, Authentication auth) {
        return horario.listarPorAlumno(alumnoId, auth);
    }

    @GetMapping("/docentes/mi-horario")
    @PreAuthorize(Acceso.ADMIN_DOCENTE)
    public List<BloqueResponse> listarPorDocente(Authentication auth) {
        return horario.listarPorDocente(auth);
    }

    @GetMapping("/aulas/{aulaId}/horario/ocupados")
    @PreAuthorize(Acceso.ADMIN)
    public List<TramoOcupado> consultarOcupados(@PathVariable Long aulaId, @RequestParam Long asignacionId,
                                               @RequestParam int dia, @RequestParam(required = false) Long excluirId) {
        return horario.consultarOcupados(aulaId, asignacionId, dia, excluirId);
    }

    @PostMapping("/aulas/{aulaId}/horario")
    @PreAuthorize(Acceso.ADMIN)
    @ResponseStatus(HttpStatus.CREATED)
    public BloqueResponse crear(@PathVariable Long aulaId, @Valid @RequestBody BloqueRequest request) {
        return horario.guardar(aulaId, null, request);
    }

    @PutMapping("/aulas/{aulaId}/horario/{id}")
    @PreAuthorize(Acceso.ADMIN)
    public BloqueResponse editar(@PathVariable Long aulaId, @PathVariable Long id,
                                 @Valid @RequestBody BloqueRequest request) {
        return horario.guardar(aulaId, id, request);
    }

    @DeleteMapping("/aulas/{aulaId}/horario/{id}")
    @PreAuthorize(Acceso.ADMIN)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long aulaId, @PathVariable Long id) {
        horario.eliminar(aulaId, id);
    }
}
