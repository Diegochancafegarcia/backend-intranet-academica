package pe.edu.colegio.intranet.auth;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import pe.edu.colegio.intranet.auth.dto.AuthDtos.AuthResponse;
import pe.edu.colegio.intranet.auth.dto.AuthDtos.ForgotPasswordRequest;
import pe.edu.colegio.intranet.auth.dto.AuthDtos.LoginRequest;
import pe.edu.colegio.intranet.auth.dto.AuthDtos.MessageResponse;
import pe.edu.colegio.intranet.auth.dto.AuthDtos.ResetPasswordRequest;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/forgot-password")
    public MessageResponse forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.solicitarRecuperacion(request.correo());
        return new MessageResponse(
                "Si el correo está registrado, recibirás un enlace para restablecer tu contraseña.");
    }

    @PostMapping("/reset-password")
    public MessageResponse resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.restablecerPassword(request.token(), request.password());
        return new MessageResponse("Tu contraseña se actualizó correctamente. Ya puedes iniciar sesión.");
    }
}
