package pe.edu.colegio.intranet.auth.dto;

import java.util.List;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank @Email String correo,
            @NotBlank String password) {
    }

    public record AuthResponse(
            String token,
            String tipo,
            long expiraEnSegundos,
            String correo,
            String nombres,
            String apellidos,
            List<String> roles) {
    }
}
