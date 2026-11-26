package pe.edu.colegio.intranet.security;

import java.util.List;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.colegio.intranet.usuario.Usuario;
import pe.edu.colegio.intranet.usuario.UsuarioRepository;

/** Carga la cuenta y sus roles (ROLE_ADMIN, ROLE_DOCENTE, ...) para Spring Security. */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public CustomUserDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String correo) throws UsernameNotFoundException {
        Usuario u = usuarioRepository.findByCorreo(correo.trim().toLowerCase())
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + correo));

        List<SimpleGrantedAuthority> autoridades = u.getRoles().stream()
                .map(r -> new SimpleGrantedAuthority("ROLE_" + r.getCodigo()))
                .toList();

        return org.springframework.security.core.userdetails.User
                .withUsername(u.getCorreo())
                .password(u.getPasswordHash())
                .authorities(autoridades)
                .disabled(!u.isActivo())
                .build();
    }
}
