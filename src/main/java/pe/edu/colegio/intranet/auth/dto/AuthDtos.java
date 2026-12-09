package pe.edu.colegio.intranet.auth.dto;

import java.util.List;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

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

    public record ForgotPasswordRequest(
            @NotBlank @Email String correo) {
    }

    public record ResetPasswordRequest(
            @NotBlank String token,
            @NotBlank @Size(min = 6, max = 100) String password) {
    }

    public record MessageResponse(String mensaje) {
    }
}
