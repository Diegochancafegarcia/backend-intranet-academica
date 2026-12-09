package pe.edu.colegio.intranet.perfil.dto;

import java.time.LocalDateTime;
import java.util.Set;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class PerfilDtos {

    private PerfilDtos() {
    }

    public record PerfilResponse(
            Long id,
            String nombres,
            String apellidos,
            String correo,
            boolean activo,
            Set<String> roles,
            LocalDateTime creadoEn) {
    }

    public record ActualizarPerfilRequest(
            @NotBlank @Size(max = 100) String nombres,
            @NotBlank @Size(max = 120) String apellidos,
            @NotBlank @Email @Size(max = 160) String correo) {
    }

    public record CambiarPasswordRequest(
            @NotBlank String passwordActual,
            @NotBlank @Size(min = 6, max = 100) String passwordNueva) {
    }

    public record MessageResponse(String mensaje) {
    }
}
