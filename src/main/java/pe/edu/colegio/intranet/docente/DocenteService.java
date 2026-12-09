package pe.edu.colegio.intranet.docente;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.colegio.intranet.docente.dto.DocenteDtos.DocenteRequest;
import pe.edu.colegio.intranet.docente.dto.DocenteDtos.DocenteResponse;
import pe.edu.colegio.intranet.shared.CodigoEscolarService;
import pe.edu.colegio.intranet.shared.exception.BusinessException;
import pe.edu.colegio.intranet.shared.exception.ResourceNotFoundException;
import pe.edu.colegio.intranet.usuario.Usuario;
import pe.edu.colegio.intranet.usuario.UsuarioRepository;

@Service
@Transactional(readOnly = true)
public class DocenteService {

    private final DocenteRepository docenteRepository;
    private final UsuarioRepository usuarioRepository;
    private final CodigoEscolarService codigos;

    public DocenteService(DocenteRepository docenteRepository, UsuarioRepository usuarioRepository,
                          CodigoEscolarService codigos) {
        this.docenteRepository = docenteRepository;
        this.usuarioRepository = usuarioRepository;
        this.codigos = codigos;
    }

    public List<DocenteResponse> listar() {
        return docenteRepository.findAll().stream().map(this::toResponse).toList();
    }

    public DocenteResponse obtener(Long id) {
        return toResponse(buscar(id));
    }

    public Docente buscar(Long id) {
        return docenteRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Docente", id));
    }

    @Transactional
    public DocenteResponse crear(DocenteRequest r) {
        Usuario usuario = usuarioRepository.findById(r.usuarioId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", r.usuarioId()));
        boolean tieneRol = usuario.getRoles().stream().anyMatch(rol -> "DOCENTE".equals(rol.getCodigo()));
        if (!tieneRol) {
            throw new BusinessException("La cuenta indicada no tiene el rol DOCENTE");
        }
        if (docenteRepository.existsByUsuario_Id(usuario.getId())) {
            throw new BusinessException("Esa cuenta ya está vinculada a un docente", HttpStatus.CONFLICT);
        }
        Docente d = new Docente();
        d.setUsuario(usuario);
        d.setCodigoDocente(codigos.asignar(CodigoEscolarService.Tipo.DOCENTE));
        d.setEspecialidad(r.especialidad());
        d.setTelefono(r.telefono());
        return toResponse(docenteRepository.save(d));
    }

    @Transactional
    public DocenteResponse actualizar(Long id, DocenteRequest r) {
        Docente d = buscar(id);
        d.setEspecialidad(r.especialidad());
        d.setTelefono(r.telefono());
        return toResponse(d);
    }

    private DocenteResponse toResponse(Docente d) {
        Usuario u = d.getUsuario();
        return new DocenteResponse(d.getId(), u.getId(), d.getCodigoDocente(), u.getNombres(), u.getApellidos(),
                u.getCorreo(), d.getEspecialidad(), d.getTelefono());
    }
}
