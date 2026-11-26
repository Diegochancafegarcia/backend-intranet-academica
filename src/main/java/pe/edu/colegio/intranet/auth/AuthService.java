package pe.edu.colegio.intranet.auth;

import java.util.List;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.colegio.intranet.auth.dto.AuthDtos.AuthResponse;
import pe.edu.colegio.intranet.auth.dto.AuthDtos.LoginRequest;
import pe.edu.colegio.intranet.security.JwtService;
import pe.edu.colegio.intranet.usuario.Rol;
import pe.edu.colegio.intranet.usuario.Usuario;
import pe.edu.colegio.intranet.usuario.UsuarioRepository;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;

    public AuthService(AuthenticationManager authenticationManager, JwtService jwtService,
                       UsuarioRepository usuarioRepository) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.usuarioRepository = usuarioRepository;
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
}
