package pe.edu.colegio.intranet.apoderado;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import pe.edu.colegio.intranet.apoderado.dto.ApoderadoDtos.ApoderadoRequest;
import pe.edu.colegio.intranet.apoderado.dto.ApoderadoDtos.ApoderadoResponse;
import pe.edu.colegio.intranet.security.Acceso;

@RestController
@RequestMapping("/api/v1/apoderados")
public class ApoderadoController {

    private final ApoderadoService apoderadoService;

    public ApoderadoController(ApoderadoService apoderadoService) {
        this.apoderadoService = apoderadoService;
    }

    @GetMapping
    @PreAuthorize(Acceso.ADMIN_DIRECTOR)
    public List<ApoderadoResponse> listar() {
        return apoderadoService.listar();
    }

    @GetMapping("/{id}")
    @PreAuthorize(Acceso.ADMIN_DIRECTOR)
    public ApoderadoResponse obtener(@PathVariable Long id) {
        return apoderadoService.obtener(id);
    }

    @PostMapping
    @PreAuthorize(Acceso.ADMIN)
    public ResponseEntity<ApoderadoResponse> crear(@Valid @RequestBody ApoderadoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(apoderadoService.crear(request));
    }
}
