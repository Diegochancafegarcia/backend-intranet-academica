package pe.edu.colegio.intranet.alumno;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.colegio.intranet.alumno.dto.AlumnoDtos.AlumnoRequest;
import pe.edu.colegio.intranet.alumno.dto.AlumnoDtos.AlumnoResponse;
import pe.edu.colegio.intranet.alumno.dto.AlumnoDtos.ApoderadoResumen;
import pe.edu.colegio.intranet.alumno.dto.AlumnoDtos.VincularApoderadoRequest;
import pe.edu.colegio.intranet.apoderado.Apoderado;
import pe.edu.colegio.intranet.apoderado.ApoderadoRepository;
import pe.edu.colegio.intranet.shared.exception.BusinessException;
import pe.edu.colegio.intranet.shared.exception.ResourceNotFoundException;

@Service
@Transactional(readOnly = true)
public class AlumnoService {

    private static final Set<String> ROLES_PERSONAL = Set.of("ROLE_ADMIN", "ROLE_DIRECTOR", "ROLE_DOCENTE");

    private final AlumnoRepository alumnoRepository;
    private final ApoderadoRepository apoderadoRepository;
    private final AlumnoApoderadoRepository alumnoApoderadoRepository;

    public AlumnoService(AlumnoRepository alumnoRepository, ApoderadoRepository apoderadoRepository,
                         AlumnoApoderadoRepository alumnoApoderadoRepository) {
        this.alumnoRepository = alumnoRepository;
        this.apoderadoRepository = apoderadoRepository;
        this.alumnoApoderadoRepository = alumnoApoderadoRepository;
    }

    public List<AlumnoResponse> listar() {
        return alumnoRepository.findAll().stream()
                .sorted(Comparator.comparing(Alumno::getApellidos).thenComparing(Alumno::getNombres))
                .map(this::toResponse)
                .toList();
    }

    /** Un apoderado solo puede consultar a los alumnos con los que tiene vínculo. */
    public AlumnoResponse obtener(Long id, Authentication auth) {
        Alumno a = buscar(id);
        verificarAcceso(id, auth);
        return toResponse(a);
    }

    public List<AlumnoResponse> misAlumnos(String correoApoderado) {
        return alumnoApoderadoRepository.findByApoderado_Usuario_Correo(correoApoderado).stream()
                .map(AlumnoApoderado::getAlumno)
                .map(this::toResponse)
                .toList();
    }

    public Alumno buscar(Long id) {
        return alumnoRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Alumno", id));
    }

    @Transactional
    public AlumnoResponse crear(AlumnoRequest r) {
        String codigo = r.codigoAlumno().trim();
        if (alumnoRepository.existsByCodigoAlumno(codigo)) {
            throw new BusinessException("Ya existe un alumno con ese código", HttpStatus.CONFLICT);
        }
        Alumno a = new Alumno();
        copiar(r, a);
        a.setCodigoAlumno(codigo);
        a.setEstado(EstadoAlumno.ACTIVO);
        return toResponse(alumnoRepository.save(a));
    }

    @Transactional
    public AlumnoResponse actualizar(Long id, AlumnoRequest r) {
        Alumno a = buscar(id);
        String codigo = r.codigoAlumno().trim();
        if (!codigo.equals(a.getCodigoAlumno()) && alumnoRepository.existsByCodigoAlumno(codigo)) {
            throw new BusinessException("Ya existe un alumno con ese código", HttpStatus.CONFLICT);
        }
        copiar(r, a);
        a.setCodigoAlumno(codigo);
        return toResponse(a);
    }

    /** Baja lógica: el alumno pasa a RETIRADO; no se borra para conservar notas y asistencia. */
    @Transactional
    public AlumnoResponse retirar(Long id) {
        Alumno a = buscar(id);
        a.setEstado(EstadoAlumno.RETIRADO);
        return toResponse(a);
    }

    @Transactional
    public AlumnoResponse vincularApoderado(Long alumnoId, VincularApoderadoRequest r) {
        Alumno alumno = buscar(alumnoId);
        Apoderado apoderado = apoderadoRepository.findById(r.apoderadoId())
                .orElseThrow(() -> new ResourceNotFoundException("Apoderado", r.apoderadoId()));
        AlumnoApoderadoId pk = new AlumnoApoderadoId(alumno.getId(), apoderado.getId());
        if (alumnoApoderadoRepository.existsById(pk)) {
            throw new BusinessException("El apoderado ya está vinculado a este alumno", HttpStatus.CONFLICT);
        }
        if (r.contactoPrincipal()) {
            alumno.getApoderados().forEach(v -> v.setContactoPrincipal(false));
        }
        AlumnoApoderado vinculo = new AlumnoApoderado();
        vinculo.setId(pk);
        vinculo.setAlumno(alumno);
        vinculo.setApoderado(apoderado);
        vinculo.setParentesco(r.parentesco().trim());
        vinculo.setContactoPrincipal(r.contactoPrincipal());
        alumno.getApoderados().add(vinculo);
        return toResponse(alumno);
    }

    /** Regla de acceso: personal del colegio ve todo; el apoderado solo a sus hijos/representados. */
    public void verificarAcceso(Long alumnoId, Authentication auth) {
        boolean personal = auth.getAuthorities().stream().anyMatch(g -> ROLES_PERSONAL.contains(g.getAuthority()));
        if (personal) {
            return;
        }
        verificarVinculoApoderado(alumnoId, auth.getName());
    }

    public void verificarVinculoApoderado(Long alumnoId, String correo) {
        if (!alumnoApoderadoRepository.existsByAlumno_IdAndApoderado_Usuario_Correo(alumnoId, correo)) {
            throw new AccessDeniedException("No tiene vínculo con este alumno");
        }
    }

    private void copiar(AlumnoRequest r, Alumno a) {
        a.setNombres(r.nombres().trim());
        a.setApellidos(r.apellidos().trim());
        a.setFechaNacimiento(r.fechaNacimiento());
        a.setSexo(r.sexo());
    }

    private AlumnoResponse toResponse(Alumno a) {
        List<ApoderadoResumen> apoderados = a.getApoderados().stream()
                .map(v -> new ApoderadoResumen(
                        v.getApoderado().getId(),
                        v.getApoderado().getUsuario().getNombres() + " " + v.getApoderado().getUsuario().getApellidos(),
                        v.getParentesco(),
                        v.isContactoPrincipal()))
                .sorted(Comparator.comparing(ApoderadoResumen::contactoPrincipal).reversed()
                        .thenComparing(ApoderadoResumen::nombreCompleto))
                .toList();
        return new AlumnoResponse(a.getId(), a.getCodigoAlumno(), a.getNombres(), a.getApellidos(),
                a.getFechaNacimiento(), a.getSexo(), a.getEstado(), apoderados);
    }
}
