package pe.edu.colegio.intranet.usuario.dto;

import java.time.LocalDateTime;
import java.util.Set;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class UsuarioDtos {

    private UsuarioDtos() {
    }

    public record UsuarioRequest(
            @NotBlank @Size(max = 100) String nombres,
            @NotBlank @Size(max = 120) String apellidos,
            @NotBlank @Email @Size(max = 160) String correo,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotEmpty Set<String> roles) {
    }

    public record UsuarioResponse(
            Long id,
            String nombres,
            String apellidos,
            String correo,
            boolean activo,
            Set<String> roles,
            LocalDateTime creadoEn) {
    }

    public record EstadoRequest(@NotNull Boolean activo) {
    }
}
