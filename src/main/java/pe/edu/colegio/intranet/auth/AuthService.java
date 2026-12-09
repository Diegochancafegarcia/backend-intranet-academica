package pe.edu.colegio.intranet.auth;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.colegio.intranet.auth.dto.AuthDtos.AuthResponse;
import pe.edu.colegio.intranet.auth.dto.AuthDtos.LoginRequest;
import pe.edu.colegio.intranet.security.JwtService;
import pe.edu.colegio.intranet.shared.exception.BusinessException;
import pe.edu.colegio.intranet.usuario.Rol;
import pe.edu.colegio.intranet.usuario.Usuario;
import pe.edu.colegio.intranet.usuario.UsuarioRepository;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final String resetUrl;
    private final long resetExpirationMinutes;

    public AuthService(AuthenticationManager authenticationManager, JwtService jwtService,
                       UsuarioRepository usuarioRepository, PasswordResetTokenRepository tokenRepository,
                       EmailService emailService, PasswordEncoder passwordEncoder,
                       @Value("${app.password-reset.url}") String resetUrl,
                       @Value("${app.password-reset.expiration-minutes}") long resetExpirationMinutes) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.usuarioRepository = usuarioRepository;
        this.tokenRepository = tokenRepository;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
        this.resetUrl = resetUrl;
        this.resetExpirationMinutes = resetExpirationMinutes;
    }

    /** Valida correo y contraseña (BCrypt) con Spring Security y devuelve el JWT. */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.correo().trim().toLowerCase(), request.password()));
        UserDetails user = (UserDetails) auth.getPrincipal();
        Usuario u = usuarioRepository.findByCorreo(user.getUsername()).orElseThrow();

        List<String> roles = u.getRoles().stream().map(Rol::getCodigo).sorted().toList();
        return new AuthResponse(jwtService.generarToken(user), "Bearer", jwtService.getExpirationSeconds(),
                u.getCorreo(), u.getNombres(), u.getApellidos(), roles);
    }

    /**
     * Genera un token de un solo uso y envía el enlace de recuperación al correo indicado.
     * No revela si el correo existe: siempre responde igual (evita enumeración de cuentas).
     */
    @Transactional
    public void solicitarRecuperacion(String correo) {
        String normalizado = correo.trim().toLowerCase();
        Usuario usuario = usuarioRepository.findByCorreo(normalizado).orElse(null);
        if (usuario == null || !usuario.isActivo()) {
            log.info("Solicitud de recuperación para un correo no registrado o inactivo: {}", normalizado);
            return;
        }

        tokenRepository.deleteByUsuario(usuario);

        PasswordResetToken token = new PasswordResetToken();
        token.setToken(UUID.randomUUID().toString().replace("-", ""));
        token.setUsuario(usuario);
        token.setExpiraEn(LocalDateTime.now().plusMinutes(resetExpirationMinutes));
        token.setUsado(false);
        tokenRepository.save(token);

        String enlace = resetUrl + "?token=" + token.getToken();
        try {
            emailService.enviarRecuperacionPassword(usuario.getCorreo(), usuario.getNombres(), enlace);
        } catch (RuntimeException ex) {
            // No se propaga el error para no filtrar si la cuenta existe; se registra para diagnóstico.
            log.error("No se pudo enviar el correo de recuperación a {}: {}", usuario.getCorreo(), ex.getMessage());
        }
    }

    /** Valida el token y reemplaza la contraseña por una nueva (cifrada con BCrypt). */
    @Transactional
    public void restablecerPassword(String tokenValor, String nuevaPassword) {
        PasswordResetToken token = tokenRepository.findByToken(tokenValor.trim())
                .orElseThrow(() -> new BusinessException(
                        "El enlace de recuperación es inválido o ya fue utilizado", HttpStatus.BAD_REQUEST));

        if (!token.estaVigente()) {
            throw new BusinessException("El enlace de recuperación expiró o ya fue utilizado",
                    HttpStatus.BAD_REQUEST);
        }

        Usuario usuario = token.getUsuario();
        if (!usuario.isActivo()) {
            throw new BusinessException("La cuenta está desactivada. Contacte al administrador.",
                    HttpStatus.BAD_REQUEST);
        }

        usuario.setPasswordHash(passwordEncoder.encode(nuevaPassword));
        token.setUsado(true);
        usuarioRepository.save(usuario);
        tokenRepository.save(token);
    }
}
