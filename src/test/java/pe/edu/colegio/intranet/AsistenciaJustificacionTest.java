package pe.edu.colegio.intranet;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;

import pe.edu.colegio.intranet.academico.AsignacionDocenteRepository;
import pe.edu.colegio.intranet.academico.BloqueHorarioRepository;
import pe.edu.colegio.intranet.academico.AsignacionDocente;
import pe.edu.colegio.intranet.academico.Aula;
import pe.edu.colegio.intranet.academico.BloqueHorario;
import pe.edu.colegio.intranet.academico.Curso;
import pe.edu.colegio.intranet.alumno.Alumno;
import pe.edu.colegio.intranet.alumno.AlumnoService;
import pe.edu.colegio.intranet.asistencia.Asistencia;
import pe.edu.colegio.intranet.asistencia.AsistenciaRepository;
import pe.edu.colegio.intranet.asistencia.AsistenciaService;
import pe.edu.colegio.intranet.asistencia.EstadoAsistencia;
import pe.edu.colegio.intranet.asistencia.EstadoJustificacion;
import pe.edu.colegio.intranet.asistencia.dto.AsistenciaDtos.AsistenciaRequest;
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
    private final MatriculaService matriculas = mock(MatriculaService.class);
    private final BloqueHorarioRepository bloques = mock(BloqueHorarioRepository.class);
    private final AsistenciaService servicio = new AsistenciaService(asistencias, matriculas,
            mock(DocenteRepository.class), mock(AsignacionDocenteRepository.class), alumnos, bloques);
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

    @Test
    void registraDosClasesDelMismoDiaConMarcasIndependientes() {
        var fecha = LocalDate.of(2026, 4, 6);
        Aula aula = new Aula();
        aula.setId(1L);
        Matricula matricula = falta.getMatricula();
        matricula.setId(2L);
        matricula.setAula(aula);
        when(matriculas.bloquearParaAsistencia(2L)).thenReturn(matricula);
        when(bloques.findByIdAndAsignacion_Aula_Id(10L, 1L))
                .thenReturn(Optional.of(clase(10L, "Matemática", 8)));
        when(bloques.findByIdAndAsignacion_Aula_Id(11L, 1L))
                .thenReturn(Optional.of(clase(11L, "Comunicación", 9)));
        when(asistencias.save(any(Asistencia.class))).thenAnswer(llamada -> llamada.getArgument(0));

        var admin = cuenta("ROLE_ADMIN");
        var primera = servicio.registrar(new AsistenciaRequest(2L, fecha, 10L, EstadoAsistencia.ASISTIO, null), admin);
        var segunda = servicio.registrar(new AsistenciaRequest(2L, fecha, 11L, EstadoAsistencia.FALTA, null), admin);

        assertEquals("Matemática", primera.cursoClase());
        assertEquals(EstadoAsistencia.ASISTIO, primera.estado());
        assertEquals("Comunicación", segunda.cursoClase());
        assertEquals(EstadoAsistencia.FALTA, segunda.estado());
        verify(asistencias).findByMatricula_IdAndFechaAndBloqueHorarioId(2L, fecha, 10L);
        verify(asistencias).findByMatricula_IdAndFechaAndBloqueHorarioId(2L, fecha, 11L);
    }

    private BloqueHorario clase(Long id, String nombre, int hora) {
        Curso curso = new Curso();
        curso.setNombre(nombre);
        AsignacionDocente asignacion = new AsignacionDocente();
        asignacion.setCurso(curso);
        BloqueHorario bloque = new BloqueHorario();
        bloque.setId(id);
        bloque.setAsignacion(asignacion);
        bloque.setDia(1);
        bloque.setInicio(LocalTime.of(hora, 0));
        bloque.setFin(LocalTime.of(hora, 45));
        return bloque;
    }

    private UsernamePasswordAuthenticationToken cuenta(String rol) {
        return new UsernamePasswordAuthenticationToken(rol + "@example.com", null,
                AuthorityUtils.createAuthorityList(rol));
    }
}
