package pe.edu.colegio.intranet.perfil;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.colegio.intranet.perfil.dto.PerfilDtos.ActualizarPerfilRequest;
import pe.edu.colegio.intranet.perfil.dto.PerfilDtos.CambiarPasswordRequest;
import pe.edu.colegio.intranet.perfil.dto.PerfilDtos.PerfilResponse;
import pe.edu.colegio.intranet.shared.exception.BusinessException;
import pe.edu.colegio.intranet.shared.exception.ResourceNotFoundException;
import pe.edu.colegio.intranet.usuario.Rol;
import pe.edu.colegio.intranet.usuario.Usuario;
import pe.edu.colegio.intranet.usuario.UsuarioRepository;

@Service
@Transactional(readOnly = true)
public class PerfilService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public PerfilService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public PerfilResponse obtener(String correo) {
        return toResponse(buscar(correo));
    }

    /** Actualiza nombres, apellidos y correo del usuario autenticado. */
    @Transactional
    public PerfilResponse actualizar(String correoActual, ActualizarPerfilRequest request) {
        Usuario usuario = buscar(correoActual);
        String nuevoCorreo = request.correo().trim().toLowerCase();

        usuarioRepository.findByCorreo(nuevoCorreo).ifPresent(otro -> {
            if (!otro.getId().equals(usuario.getId())) {
                throw new BusinessException("Ya existe otro usuario con ese correo", HttpStatus.CONFLICT);
            }
        });

        usuario.setNombres(request.nombres().trim());
        usuario.setApellidos(request.apellidos().trim());
        usuario.setCorreo(nuevoCorreo);
        return toResponse(usuarioRepository.save(usuario));
    }

    /** Cambia la contraseña verificando primero la contraseña actual. */
    @Transactional
    public void cambiarPassword(String correo, CambiarPasswordRequest request) {
        Usuario usuario = buscar(correo);
        if (!passwordEncoder.matches(request.passwordActual(), usuario.getPasswordHash())) {
            throw new BusinessException("La contraseña actual no es correcta");
        }
        if (passwordEncoder.matches(request.passwordNueva(), usuario.getPasswordHash())) {
            throw new BusinessException("La nueva contraseña debe ser diferente a la actual");
        }
        usuario.setPasswordHash(passwordEncoder.encode(request.passwordNueva()));
        usuarioRepository.save(usuario);
    }

    private Usuario buscar(String correo) {
        return usuarioRepository.findByCorreo(correo.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("El usuario autenticado no existe"));
    }

    private PerfilResponse toResponse(Usuario u) {
        Set<String> roles = u.getRoles().stream()
                .map(Rol::getCodigo)
                .sorted()
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return new PerfilResponse(u.getId(), u.getNombres(), u.getApellidos(), u.getCorreo(),
                u.isActivo(), roles, u.getCreadoEn());
    }
}
