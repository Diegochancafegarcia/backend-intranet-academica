package pe.edu.colegio.intranet.apoderado;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.colegio.intranet.apoderado.dto.ApoderadoDtos.ApoderadoRequest;
import pe.edu.colegio.intranet.apoderado.dto.ApoderadoDtos.ApoderadoResponse;
import pe.edu.colegio.intranet.shared.exception.BusinessException;
import pe.edu.colegio.intranet.shared.exception.ResourceNotFoundException;
import pe.edu.colegio.intranet.usuario.Usuario;
import pe.edu.colegio.intranet.usuario.UsuarioRepository;

@Service
@Transactional(readOnly = true)
public class ApoderadoService {

    private final ApoderadoRepository apoderadoRepository;
    private final UsuarioRepository usuarioRepository;

    public ApoderadoService(ApoderadoRepository apoderadoRepository, UsuarioRepository usuarioRepository) {
        this.apoderadoRepository = apoderadoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    public List<ApoderadoResponse> listar() {
        return apoderadoRepository.findAll().stream().map(this::toResponse).toList();
    }

    public ApoderadoResponse obtener(Long id) {
        Apoderado a = apoderadoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Apoderado", id));
        return toResponse(a);
    }

    @Transactional
    public ApoderadoResponse crear(ApoderadoRequest r) {
        Usuario usuario = usuarioRepository.findById(r.usuarioId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", r.usuarioId()));
        boolean tieneRol = usuario.getRoles().stream().anyMatch(rol -> "APODERADO".equals(rol.getCodigo()));
        if (!tieneRol) {
            throw new BusinessException("La cuenta indicada no tiene el rol APODERADO");
        }
        if (apoderadoRepository.existsByUsuario_Id(usuario.getId())) {
            throw new BusinessException("Esa cuenta ya está vinculada a un apoderado", HttpStatus.CONFLICT);
        }
        if (apoderadoRepository.existsByDocumento(r.documento().trim())) {
            throw new BusinessException("Ya existe un apoderado con ese documento", HttpStatus.CONFLICT);
        }
        Apoderado a = new Apoderado();
        a.setUsuario(usuario);
        a.setDocumento(r.documento().trim());
        a.setTelefono(r.telefono());
        return toResponse(apoderadoRepository.save(a));
    }

    private ApoderadoResponse toResponse(Apoderado a) {
        Usuario u = a.getUsuario();
        return new ApoderadoResponse(a.getId(), u.getId(), a.getDocumento(), u.getNombres(), u.getApellidos(),
                u.getCorreo(), a.getTelefono());
    }
}
