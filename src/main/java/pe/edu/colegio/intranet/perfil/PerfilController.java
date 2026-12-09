package pe.edu.colegio.intranet.perfil;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import pe.edu.colegio.intranet.perfil.dto.PerfilDtos.ActualizarPerfilRequest;
import pe.edu.colegio.intranet.perfil.dto.PerfilDtos.CambiarPasswordRequest;
import pe.edu.colegio.intranet.perfil.dto.PerfilDtos.MessageResponse;
import pe.edu.colegio.intranet.perfil.dto.PerfilDtos.PerfilResponse;

/** Datos del usuario autenticado (cada quien ve y edita su propio perfil). */
@RestController
@RequestMapping("/api/v1/perfil")
public class PerfilController {

    private final PerfilService perfilService;

    public PerfilController(PerfilService perfilService) {
        this.perfilService = perfilService;
    }

    @GetMapping
    public PerfilResponse obtener(@AuthenticationPrincipal UserDetails user) {
        return perfilService.obtener(user.getUsername());
    }

    @PutMapping
    public PerfilResponse actualizar(@AuthenticationPrincipal UserDetails user,
                                     @Valid @RequestBody ActualizarPerfilRequest request) {
        return perfilService.actualizar(user.getUsername(), request);
    }

    @PostMapping("/password")
    public MessageResponse cambiarPassword(@AuthenticationPrincipal UserDetails user,
                                           @Valid @RequestBody CambiarPasswordRequest request) {
        perfilService.cambiarPassword(user.getUsername(), request);
        return new MessageResponse("Contraseña actualizada correctamente.");
    }
}
