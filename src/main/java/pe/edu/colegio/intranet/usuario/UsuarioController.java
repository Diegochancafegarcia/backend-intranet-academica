package pe.edu.colegio.intranet.usuario;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import pe.edu.colegio.intranet.security.Acceso;
import pe.edu.colegio.intranet.usuario.dto.UsuarioDtos.EstadoRequest;
import pe.edu.colegio.intranet.usuario.dto.UsuarioDtos.UsuarioRequest;
import pe.edu.colegio.intranet.usuario.dto.UsuarioDtos.UsuarioResponse;

@RestController
@RequestMapping("/api/v1/usuarios")
@PreAuthorize(Acceso.ADMIN)
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public List<UsuarioResponse> listar() {
        return usuarioService.listar();
    }

    @GetMapping("/{id}")
    public UsuarioResponse obtener(@PathVariable Long id) {
        return usuarioService.obtener(id);
    }

    @PostMapping
    public ResponseEntity<UsuarioResponse> crear(@Valid @RequestBody UsuarioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.crear(request));
    }

    @PatchMapping("/{id}/estado")
    public UsuarioResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoRequest request) {
        return usuarioService.cambiarEstado(id, request);
    }
}
