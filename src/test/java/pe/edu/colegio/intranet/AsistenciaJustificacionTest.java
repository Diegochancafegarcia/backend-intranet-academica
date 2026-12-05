package pe.edu.colegio.intranet;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;

import pe.edu.colegio.intranet.academico.AsignacionDocenteRepository;
import pe.edu.colegio.intranet.alumno.Alumno;
import pe.edu.colegio.intranet.alumno.AlumnoService;
import pe.edu.colegio.intranet.asistencia.Asistencia;
import pe.edu.colegio.intranet.asistencia.AsistenciaRepository;
import pe.edu.colegio.intranet.asistencia.AsistenciaService;
import pe.edu.colegio.intranet.asistencia.EstadoAsistencia;
import pe.edu.colegio.intranet.asistencia.EstadoJustificacion;
import pe.edu.colegio.intranet.asistencia.dto.AsistenciaDtos.AsistenciaUpdateRequest;
import pe.edu.colegio.intranet.docente.DocenteRepository;
import pe.edu.colegio.intranet.matricula.Matricula;
import pe.edu.colegio.intranet.matricula.MatriculaService;
import pe.edu.colegio.intranet.shared.exception.BusinessException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AsistenciaJustificacionTest {

    private final AsistenciaRepository asistencias = mock(AsistenciaRepository.class);
    private final AlumnoService alumnos = mock(AlumnoService.class);
    private final AsistenciaService servicio = new AsistenciaService(asistencias, mock(MatriculaService.class),
            mock(DocenteRepository.class), mock(AsignacionDocenteRepository.class), alumnos);
    private final Asistencia falta = new Asistencia();

    @BeforeEach
    void prepararFalta() {
        Alumno alumno = new Alumno();
        alumno.setId(10L);
        Matricula matricula = new Matricula();
        matricula.setAlumno(alumno);
        falta.setMatricula(matricula);
        falta.setEstado(EstadoAsistencia.FALTA);
        when(asistencias.buscarParaActualizar(20L)).thenReturn(Optional.of(falta));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void registraYResuelveUnaVez(boolean aceptar) {
        var apoderado = cuenta("ROLE_APODERADO");
        var admin = cuenta("ROLE_ADMIN");
        var solicitud = servicio.solicitarJustificacion(20L, " Motivo de prueba ", apoderado);

        assertEquals("Motivo de prueba", solicitud.motivoJustificacion());
        assertEquals(EstadoJustificacion.PENDIENTE, solicitud.estadoJustificacion());
        assertEquals(EstadoAsistencia.FALTA, solicitud.estado());
        assertThrows(BusinessException.class, () -> servicio.solicitarJustificacion(20L, "Duplicada", apoderado));

        var resolucion = servicio.revisarJustificacion(20L, aceptar, admin);
        assertEquals(aceptar ? EstadoJustificacion.ACEPTADA : EstadoJustificacion.RECHAZADA,
                resolucion.estadoJustificacion());
        assertEquals(aceptar ? EstadoAsistencia.JUSTIFICADA : EstadoAsistencia.FALTA, resolucion.estado());
        assertThrows(BusinessException.class, () -> servicio.revisarJustificacion(20L, !aceptar, admin));
    }

    @Test
    void exigeVinculoDelApoderadoAntesDeRegistrarElMotivo() {
        var apoderado = cuenta("ROLE_APODERADO");
        doThrow(new AccessDeniedException("Sin vínculo"))
                .when(alumnos).verificarVinculoApoderado(10L, apoderado.getName());

        assertThrows(AccessDeniedException.class, () -> servicio.solicitarJustificacion(20L, "Motivo", apoderado));
        assertNull(falta.getEstadoJustificacion());
    }

    @Test
    void corrigeEstadoYObservacionDelRegistroExistente() {
        var respuesta = servicio.corregir(20L, new AsistenciaUpdateRequest(EstadoAsistencia.TARDANZA, "Llegó tarde"),
                cuenta("ROLE_ADMIN"));
        assertEquals(EstadoAsistencia.TARDANZA, respuesta.estado());
        assertEquals("Llegó tarde", respuesta.observacion());
    }

    @Test
    void protegeElEstadoDeUnaFaltaConJustificacionPendiente() {
        var admin = cuenta("ROLE_ADMIN");
        servicio.solicitarJustificacion(20L, "Motivo de prueba", cuenta("ROLE_APODERADO"));

        assertThrows(BusinessException.class, () ->
                servicio.corregir(20L, new AsistenciaUpdateRequest(EstadoAsistencia.ASISTIO, ""), admin));
        var respuesta = servicio.corregir(20L, new AsistenciaUpdateRequest(EstadoAsistencia.FALTA, "En revisión"), admin);
        assertEquals(EstadoJustificacion.PENDIENTE, respuesta.estadoJustificacion());
        assertEquals("Motivo de prueba", respuesta.motivoJustificacion());
    }

    private UsernamePasswordAuthenticationToken cuenta(String rol) {
        return new UsernamePasswordAuthenticationToken(rol + "@example.com", null,
                AuthorityUtils.createAuthorityList(rol));
    }
}
