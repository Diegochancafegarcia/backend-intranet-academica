package pe.edu.colegio.intranet.calificacion;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.colegio.intranet.alumno.AlumnoService;
import pe.edu.colegio.intranet.asistencia.AsistenciaService;
import pe.edu.colegio.intranet.asistencia.EstadoAsistencia;
import pe.edu.colegio.intranet.matricula.MatriculaRepository;
import pe.edu.colegio.intranet.calificacion.BoletaController.BoletaPublicada;
import pe.edu.colegio.intranet.calificacion.BoletaController.Publicacion;
import pe.edu.colegio.intranet.calificacion.dto.CalificacionDtos.CalificacionResponse;
import pe.edu.colegio.intranet.shared.exception.BusinessException;

@Service
public class BoletaService {
    private final JdbcTemplate jdbc;
    private final MatriculaRepository matriculas;
    private final AlumnoService alumnos;
    private final CalificacionService notas;
    private final AsistenciaService asistencias;

    public BoletaService(JdbcTemplate jdbc, MatriculaRepository matriculas, AlumnoService alumnos,
                         CalificacionService notas, AsistenciaService asistencias) {
        this.jdbc = jdbc;
        this.matriculas = matriculas;
        this.alumnos = alumnos;
        this.notas = notas;
        this.asistencias = asistencias;
    }

    public List<BoletaPublicada> listar(Long alumnoId, Authentication auth) {
        alumnos.verificarAcceso(alumnoId, auth);
        return jdbc.query("""
                SELECT b.matricula_id, l.anio, b.bimestre FROM boletas_bimestrales b
                JOIN matriculas m ON m.id=b.matricula_id JOIN aulas a ON a.id=m.aula_id
                JOIN anios_lectivos l ON l.id=a.anio_lectivo_id
                WHERE m.alumno_id=? ORDER BY l.anio DESC, b.bimestre DESC, b.matricula_id
                """, (rs, row) -> new BoletaPublicada(rs.getLong(1), rs.getInt(2), rs.getInt(3)), alumnoId);
    }

    public byte[] descargar(Long alumnoId, Long matriculaId, int bimestre, Authentication auth) {
        alumnos.verificarAcceso(alumnoId, auth);
        return jdbc.query("""
                SELECT b.pdf FROM boletas_bimestrales b JOIN matriculas m ON m.id=b.matricula_id
                WHERE m.alumno_id=? AND b.matricula_id=? AND b.bimestre=?
                """, (rs, row) -> rs.getBytes(1), alumnoId, matriculaId, bimestre).stream().findFirst()
                .orElseThrow(() -> new BusinessException("La boleta no está publicada", HttpStatus.NOT_FOUND));
    }

    @Transactional(rollbackFor = IOException.class)
    public void publicar(Long alumnoId, Publicacion p, Authentication auth) throws IOException {
        var matricula = matriculas.findById(p.matriculaId())
                .filter(m -> m.getAlumno().getId().equals(alumnoId))
                .orElseThrow(() -> new BusinessException("Matrícula no encontrada", HttpStatus.NOT_FOUND));
        var alumno = matricula.getAlumno();
        var aula = matricula.getAula();
        var anio = aula.getAnioLectivo();
        if (p.desde().isAfter(p.hasta()) || p.desde().isBefore(anio.getFechaInicio())
                || p.hasta().isAfter(anio.getFechaFin())) {
            throw new BusinessException("El rango debe estar dentro del año lectivo", HttpStatus.BAD_REQUEST);
        }

        var notasAlumno = notas.listarPorAlumno(alumnoId, auth);
        if (!cursosPendientes(p.matriculaId(), p.bimestre()).isEmpty()) {
            throw new BusinessException("Hay cursos con evaluaciones iniciadas cuyo promedio aún está pendiente");
        }
        var calificaciones = notasAlumno.stream()
                .filter(n -> n.matriculaId().equals(p.matriculaId()) && n.periodo().equals(p.bimestre()))
                .sorted(Comparator.comparing(CalificacionResponse::curso))
                .toList();
        if (calificaciones.isEmpty()) {
            throw new BusinessException("Este bimestre todavía no tiene notas para la matrícula", HttpStatus.BAD_REQUEST);
        }
        var marcas = asistencias.listarPorMatricula(p.matriculaId(), auth).stream()
                .filter(a -> !a.fecha().isBefore(p.desde()) && !a.fecha().isAfter(p.hasta()))
                .toList();

        List<String> contenido = new ArrayList<>();
        contenido.add("I.E. N.° 80892 Santa Rosa de Lima");
        contenido.add("Boleta de calificaciones — Bimestre " + p.bimestre() + " / " + anio.getAnio());
        contenido.add(alumno.getNombres() + " " + alumno.getApellidos() + " (" + alumno.getCodigoAlumno() + ")");
        contenido.add(aula.getGrado().getNombre() + " — Sección " + aula.getSeccion());
        contenido.add("Periodo de asistencia: " + p.desde() + " al " + p.hasta());
        contenido.add("");
        contenido.add("Calificaciones (escala de 0 a 20)");
        for (var nota : calificaciones) {
            contenido.add(nota.curso() + " — " + nota.nota().toPlainString());
            if (nota.observacion() != null && !nota.observacion().isBlank()) {
                contenido.add("Observación: " + nota.observacion());
            }
        }
        contenido.add("");
        contenido.add("Asistencia — cantidad de registros");
        for (var estado : EstadoAsistencia.values()) {
            long diarios = marcas.stream().filter(a -> a.estado() == estado && a.bloqueHorarioId() == null).count();
            long porClase = marcas.stream().filter(a -> a.estado() == estado && a.bloqueHorarioId() != null).count();
            contenido.add(estado + ": " + diarios + " diarios, " + porClase + " por clase");
        }
        if (p.bimestre() == 4) {
            var matriculasDelAnio = jdbc.queryForList("""
                    SELECT m.id FROM matriculas m JOIN aulas a ON a.id=m.aula_id
                    WHERE m.alumno_id=? AND a.anio_lectivo_id=?
                    """, Long.class, alumnoId, anio.getId());
            agregarResumenAnual(contenido, notasAlumno.stream()
                    .filter(n -> matriculasDelAnio.contains(n.matriculaId()))
                    .filter(n -> !cursosPendientes(n.matriculaId(), n.periodo()).contains(n.cursoId()))
                    .toList());
        }
        byte[] pdf = BoletaPdf.generar(contenido);
        jdbc.update("""
                INSERT INTO boletas_bimestrales (matricula_id, bimestre, pdf) VALUES (?, ?, ?)
                ON DUPLICATE KEY UPDATE pdf=?
                """, p.matriculaId(), p.bimestre(), pdf, pdf);
    }

    private List<Long> cursosPendientes(Long matricula, Integer periodo) {
        return jdbc.queryForList("""
                SELECT DISTINCT e.curso_id FROM notas_evaluacion e
                WHERE e.matricula_id=? AND e.bimestre=? AND NOT EXISTS (
                    SELECT 1 FROM calificaciones c JOIN calificaciones_calculadas g ON g.calificacion_id=c.id
                    WHERE c.matricula_id=e.matricula_id AND c.curso_id=e.curso_id AND c.periodo=e.bimestre
                )
                """, Long.class, matricula, periodo);
    }

    private void agregarResumenAnual(List<String> contenido, List<CalificacionResponse> notasDelAnio) {
        contenido.add("");
        contenido.add("Resumen anual por curso");
        contenido.add("Cada bimestre tiene el mismo peso. El promedio requiere cuatro notas.");
        var notasPorCurso = notasDelAnio.stream().collect(Collectors.groupingBy(CalificacionResponse::cursoId));
        notasPorCurso.values().stream()
                .sorted(Comparator.comparing(curso -> curso.get(0).curso()))
                .forEach(curso -> {
                    contenido.add(curso.get(0).curso());
                    var notasPorBimestre = curso.stream().collect(Collectors.groupingBy(CalificacionResponse::periodo));
                    List<String> periodos = new ArrayList<>();
                    List<BigDecimal> consolidadas = new ArrayList<>();
                    for (int bimestre = 1; bimestre <= 4; bimestre++) {
                        var valores = notasPorBimestre.getOrDefault(bimestre, List.of()).stream()
                                .map(n -> n.nota().stripTrailingZeros()).distinct().toList();
                        if (valores.size() == 1) {
                            BigDecimal valor = valores.get(0);
                            consolidadas.add(valor);
                            periodos.add(bimestre + ": " + mostrarNota(valor));
                        } else {
                            periodos.add(bimestre + (valores.isEmpty() ? ": Pendiente" : ": Por revisar"));
                        }
                    }
                    contenido.add(String.join("   |   ", periodos));
                    String promedio = "Pendiente";
                    if (consolidadas.size() == 4) {
                        var total = consolidadas.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
                        promedio = mostrarNota(total.divide(BigDecimal.valueOf(4), 2, RoundingMode.HALF_UP));
                    }
                    contenido.add("Promedio anual: " + promedio);
                });
    }

    private String mostrarNota(BigDecimal nota) {
        return nota.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }
}
