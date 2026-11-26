package pe.edu.colegio.intranet.usuario;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.colegio.intranet.shared.exception.BusinessException;
import pe.edu.colegio.intranet.shared.exception.ResourceNotFoundException;
import pe.edu.colegio.intranet.usuario.dto.UsuarioDtos.EstadoRequest;
import pe.edu.colegio.intranet.usuario.dto.UsuarioDtos.UsuarioRequest;
import pe.edu.colegio.intranet.usuario.dto.UsuarioDtos.UsuarioResponse;

@Service
@Transactional(readOnly = true)
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, RolRepository rolRepository,
                          PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAll().stream().map(this::toResponse).toList();
    }

    public UsuarioResponse obtener(Long id) {
        return toResponse(buscar(id));
    }

    public Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", id));
    }

    @Transactional
    public UsuarioResponse crear(UsuarioRequest r) {
        String correo = r.correo().trim().toLowerCase();
        if (usuarioRepository.existsByCorreo(correo)) {
            throw new BusinessException("Ya existe un usuario con ese correo", HttpStatus.CONFLICT);
        }
        Set<Rol> roles = new HashSet<>();
        for (String codigo : r.roles()) {
            Rol rol = rolRepository.findByCodigo(codigo.trim().toUpperCase())
                    .orElseThrow(() -> new BusinessException("El rol no existe: " + codigo));
            roles.add(rol);
        }
        Usuario u = new Usuario();
        u.setNombres(r.nombres().trim());
        u.setApellidos(r.apellidos().trim());
        u.setCorreo(correo);
        u.setPasswordHash(passwordEncoder.encode(r.password()));
        u.setActivo(true);
        u.setRoles(roles);
        return toResponse(usuarioRepository.save(u));
    }

    @Transactional
    public UsuarioResponse cambiarEstado(Long id, EstadoRequest r) {
        Usuario u = buscar(id);
        u.setActivo(r.activo());
        return toResponse(u);
    }

    private UsuarioResponse toResponse(Usuario u) {
        Set<String> roles = u.getRoles().stream().map(Rol::getCodigo).collect(Collectors.toSet());
        return new UsuarioResponse(u.getId(), u.getNombres(), u.getApellidos(), u.getCorreo(),
                u.isActivo(), roles, u.getCreadoEn());
    }
}
