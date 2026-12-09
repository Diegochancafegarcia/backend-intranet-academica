package pe.edu.colegio.intranet.calificacion;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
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
    private record PeriodoMatricula(long matricula, int bimestre) {}
    private record NotaPendiente(long matricula, long curso, int bimestre) {}
    private record Criterio(long matricula, long curso, int bimestre, String tipo, BigDecimal promedio) {}
    private record TipoEvaluacion(String codigo, String etiqueta) {}

    private static final List<TipoEvaluacion> CRITERIOS = List.of(
            new TipoEvaluacion("PRACTICA", "Prácticas semanales"),
            new TipoEvaluacion("PARTICIPACION", "Participación"),
            new TipoEvaluacion("MENSUAL", "Examen mensual"),
            new TipoEvaluacion("BIMESTRAL", "Examen bimestral"));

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
                .filter(n -> n.matriculaId().equals(p.matriculaId()) && n.periodo().equals(p.bimestre())).toList();
        if (calificaciones.isEmpty()) {
            throw new BusinessException("Este bimestre todavía no tiene notas para la matrícula", HttpStatus.BAD_REQUEST);
        }
        var marcas = asistencias.listarPorMatricula(p.matriculaId(), auth).stream()
                .filter(a -> !a.fecha().isBefore(p.desde()) && !a.fecha().isAfter(p.hasta()))
                .toList();

        List<BoletaPdf.Asistencia> totalesAsistencia = new ArrayList<>();
        for (var estado : EstadoAsistencia.values()) {
            long diarios = marcas.stream().filter(a -> a.estado() == estado && a.bloqueHorarioId() == null).count();
            long porClase = marcas.stream().filter(a -> a.estado() == estado && a.bloqueHorarioId() != null).count();
            totalesAsistencia.add(new BoletaPdf.Asistencia(estadoAsistencia(estado), diarios, porClase));
        }
        var areas = prepararAreas(alumnoId, aula.getId(), anio.getId(), p, notasAlumno);
        var observaciones = calificaciones.stream()
                .filter(n -> n.observacion() != null && !n.observacion().isBlank())
                .map(n -> new BoletaPdf.Observacion(n.curso(), n.observacion())).toList();
        byte[] pdf = BoletaPdf.generar(new BoletaPdf.Libreta(anio.getAnio(), p.bimestre(),
                aula.getGrado().getNombre(), aula.getSeccion(), alumno.getCodigoAlumno(),
                alumno.getApellidos() + ", " + alumno.getNombres(), p.desde(), p.hasta(),
                areas, totalesAsistencia, observaciones));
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

    private List<BoletaPdf.Area> prepararAreas(Long alumno, Long aula, Long anio, Publicacion p,
                                               List<CalificacionResponse> notasAlumno) {
        var matriculasDelAnio = Set.copyOf(jdbc.queryForList("""
                SELECT m.id FROM matriculas m JOIN aulas a ON a.id=m.aula_id
                WHERE m.alumno_id=? AND a.anio_lectivo_id=?
                """, Long.class, alumno, anio));
        var publicadas = Set.copyOf(jdbc.query("""
                SELECT b.matricula_id,b.bimestre FROM boletas_bimestrales b
                JOIN matriculas m ON m.id=b.matricula_id JOIN aulas a ON a.id=m.aula_id
                WHERE m.alumno_id=? AND a.anio_lectivo_id=?
                """, (rs, fila) -> new PeriodoMatricula(rs.getLong(1), rs.getInt(2)), alumno, anio));
        var pendientes = Set.copyOf(jdbc.query("""
                SELECT DISTINCT e.matricula_id,e.curso_id,e.bimestre FROM notas_evaluacion e
                JOIN matriculas m ON m.id=e.matricula_id JOIN aulas a ON a.id=m.aula_id
                WHERE m.alumno_id=? AND a.anio_lectivo_id=? AND NOT EXISTS (
                    SELECT 1 FROM calificaciones c JOIN calificaciones_calculadas g ON g.calificacion_id=c.id
                    WHERE c.matricula_id=e.matricula_id AND c.curso_id=e.curso_id AND c.periodo=e.bimestre
                )
                """, (rs, fila) -> new NotaPendiente(rs.getLong(1), rs.getLong(2), rs.getInt(3)), alumno, anio));
        var seleccionadas = notasAlumno.stream()
                .filter(n -> matriculasDelAnio.contains(n.matriculaId()))
                .filter(n -> p.bimestre() == 4 ||
                        (n.periodo().equals(p.bimestre()) && n.matriculaId().equals(p.matriculaId())) ||
                        (n.periodo() < p.bimestre() && publicadas.contains(new PeriodoMatricula(n.matriculaId(), n.periodo()))))
                .filter(n -> !pendientes.contains(new NotaPendiente(n.matriculaId(), n.cursoId(), n.periodo())))
                .collect(Collectors.groupingBy(CalificacionResponse::cursoId));
        var criterios = jdbc.query("""
                SELECT e.matricula_id,e.curso_id,e.bimestre,e.tipo,AVG(e.nota) FROM notas_evaluacion e
                JOIN matriculas m ON m.id=e.matricula_id JOIN aulas a ON a.id=m.aula_id
                WHERE m.alumno_id=? AND a.anio_lectivo_id=? AND e.nota IS NOT NULL
                GROUP BY e.matricula_id,e.curso_id,e.bimestre,e.tipo
                """, (rs, fila) -> new Criterio(rs.getLong(1), rs.getLong(2), rs.getInt(3),
                        rs.getString(4), rs.getBigDecimal(5)), alumno, anio)
                .stream().collect(Collectors.groupingBy(Criterio::curso));
        Map<Long, String> nombres = new HashMap<>();
        jdbc.query("""
                SELECT DISTINCT c.id,c.nombre FROM asignaciones_docentes d JOIN cursos c ON c.id=d.curso_id
                WHERE d.aula_id=?
                """, rs -> { nombres.put(rs.getLong(1), rs.getString(2)); }, aula);
        seleccionadas.forEach((id, notasCurso) -> nombres.putIfAbsent(id, notasCurso.get(0).curso()));

        return nombres.entrySet().stream()
                .sorted(Map.Entry.comparingByValue(String.CASE_INSENSITIVE_ORDER))
                .map(curso -> crearArea(curso.getValue(), seleccionadas.getOrDefault(curso.getKey(), List.of()),
                        criterios.getOrDefault(curso.getKey(), List.of()), p.bimestre() == 4))
                .toList();
    }

    private BoletaPdf.Area crearArea(String curso, List<CalificacionResponse> notas, List<Criterio> criterios,
                                    boolean cierreAnual) {
        List<BoletaPdf.Fila> filas = new ArrayList<>();
        List<String> finales = new ArrayList<>();
        List<BigDecimal> notasAnuales = new ArrayList<>();
        var porBimestre = notas.stream().collect(Collectors.groupingBy(CalificacionResponse::periodo));
        for (var criterio : CRITERIOS) {
            List<String> notasCriterio = new ArrayList<>();
            for (int bimestre = 1; bimestre <= 4; bimestre++) {
                var periodo = porBimestre.getOrDefault(bimestre, List.of());
                var valores = criterios.stream().filter(c -> c.tipo().equals(criterio.codigo())
                        && periodo.stream().anyMatch(n -> n.matriculaId() == c.matricula() && n.periodo() == c.bimestre()))
                        .map(c -> c.promedio().stripTrailingZeros()).distinct().toList();
                notasCriterio.add(valorCelda(valores));
            }
            filas.add(new BoletaPdf.Fila(criterio.etiqueta(), notasCriterio, false));
        }
        for (int bimestre = 1; bimestre <= 4; bimestre++) {
            var valores = porBimestre.getOrDefault(bimestre, List.of()).stream()
                    .map(n -> n.nota().stripTrailingZeros()).distinct().toList();
            finales.add(valorCelda(valores));
            if (valores.size() == 1) notasAnuales.add(valores.get(0));
        }
        filas.add(new BoletaPdf.Fila("Nota final del área", finales, true));
        String anual = cierreAnual ? "Pendiente" : "-";
        if (cierreAnual && notasAnuales.size() == 4) {
            var suma = notasAnuales.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            anual = mostrarNota(suma.divide(BigDecimal.valueOf(4), 2, RoundingMode.HALF_UP));
        }
        return new BoletaPdf.Area(curso, filas, anual);
    }

    private String valorCelda(List<BigDecimal> valores) {
        if (valores.isEmpty()) return "-";
        return valores.size() == 1 ? mostrarNota(valores.get(0)) : "Revisar";
    }

    private String estadoAsistencia(EstadoAsistencia estado) {
        return switch (estado) {
            case ASISTIO -> "Asistió";
            case TARDANZA -> "Tardanza";
            case FALTA -> "Falta";
            case JUSTIFICADA -> "Justificada";
        };
    }

    private String mostrarNota(BigDecimal nota) {
        return nota.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }
}
