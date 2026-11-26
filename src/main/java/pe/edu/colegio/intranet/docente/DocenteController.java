package pe.edu.colegio.intranet.docente;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import pe.edu.colegio.intranet.docente.dto.DocenteDtos.DocenteRequest;
import pe.edu.colegio.intranet.docente.dto.DocenteDtos.DocenteResponse;
import pe.edu.colegio.intranet.security.Acceso;

@RestController
@RequestMapping("/api/v1/docentes")
public class DocenteController {

    private final DocenteService docenteService;

    public DocenteController(DocenteService docenteService) {
        this.docenteService = docenteService;
    }

    @GetMapping
    @PreAuthorize(Acceso.ADMIN_DIRECTOR)
    public List<DocenteResponse> listar() {
        return docenteService.listar();
    }

    @GetMapping("/{id}")
    @PreAuthorize(Acceso.ADMIN_DIRECTOR)
    public DocenteResponse obtener(@PathVariable Long id) {
        return docenteService.obtener(id);
    }

    @PostMapping
    @PreAuthorize(Acceso.ADMIN)
    public ResponseEntity<DocenteResponse> crear(@Valid @RequestBody DocenteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(docenteService.crear(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize(Acceso.ADMIN)
    public DocenteResponse actualizar(@PathVariable Long id, @Valid @RequestBody DocenteRequest request) {
        return docenteService.actualizar(id, request);
    }
}
