package pe.edu.colegio.intranet.calificacion;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.colegio.intranet.academico.AsignacionDocenteRepository;
import pe.edu.colegio.intranet.calificacion.EvaluacionController.*;
import pe.edu.colegio.intranet.docente.Docente;
import pe.edu.colegio.intranet.docente.DocenteRepository;
import pe.edu.colegio.intranet.shared.exception.BusinessException;

@Service
public class EvaluacionService {
    private static final Map<Tipo, Integer> PESOS = Map.of(
            Tipo.PRACTICA, 30, Tipo.PARTICIPACION, 15, Tipo.MENSUAL, 20, Tipo.BIMESTRAL, 35);

    private final JdbcTemplate jdbc;
    private final DocenteRepository docentes;
    private final AsignacionDocenteRepository asignaciones;

    public EvaluacionService(JdbcTemplate jdbc, DocenteRepository docentes, AsignacionDocenteRepository asignaciones) {
        this.jdbc = jdbc;
        this.docentes = docentes;
        this.asignaciones = asignaciones;
    }

    @Transactional(readOnly = true)
    public Planilla consultar(Long aula, Long curso, int bimestre, Authentication auth) {
        validarAcceso(aula, curso, bimestre, auth);
        return leerPlanilla(aula, curso, bimestre);
    }

    @Transactional
    public Planilla guardar(Long aula, Long curso, int bimestre, Guardar datos, Authentication auth) {
        Docente docente = validarAcceso(aula, curso, bimestre, auth);
        boolean semanaValida = switch (datos.tipo()) {
            case PRACTICA, PARTICIPACION -> datos.semana() >= 1 && datos.semana() <= 8;
            case MENSUAL -> datos.semana() == 4;
            case BIMESTRAL -> datos.semana() == 8;
        };
        if (!semanaValida) throw new BusinessException("La semana no corresponde a esa evaluación");
        if (datos.marcas().stream().map(Marca::matriculaId).distinct().count() != datos.marcas().size()) {
            throw new BusinessException("Hay matrículas repetidas en la planilla");
        }

        for (Marca marca : datos.marcas().stream().sorted(Comparator.comparing(Marca::matriculaId)).toList()) {
            if (marca.estado() == Estado.CALIFICADA && marca.nota() == null
                    || marca.estado() != Estado.CALIFICADA && marca.nota() != null) {
                throw new BusinessException("Indique una nota solo para las evaluaciones calificadas");
            }
            bloquearMatriculaActiva(aula, marca.matriculaId());
            if (marca.estado() == Estado.PENDIENTE) {
                jdbc.update("""
                        DELETE FROM notas_evaluacion
                        WHERE matricula_id=? AND curso_id=? AND bimestre=? AND tipo=? AND semana=?
                        """, marca.matriculaId(), curso, bimestre, datos.tipo().name(), datos.semana());
            } else {
                jdbc.update("""
                        INSERT INTO notas_evaluacion (matricula_id, curso_id, bimestre, tipo, semana, nota)
                        VALUES (?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE nota=?
                        """, marca.matriculaId(), curso, bimestre, datos.tipo().name(), datos.semana(),
                        marca.nota(), marca.nota());
            }
            actualizarPromedio(marca.matriculaId(), curso, bimestre, docente.getId(), aula);
        }
        return leerPlanilla(aula, curso, bimestre);
    }

    private Docente validarAcceso(Long aula, Long curso, int bimestre, Authentication auth) {
        if (bimestre < 1 || bimestre > 4) throw new BusinessException("El bimestre debe estar entre 1 y 4");
        return docenteAsignado(aula, curso, auth);
    }

    private void bloquearMatriculaActiva(Long aula, Long matricula) {
        var encontrada = jdbc.queryForList("""
                SELECT id FROM matriculas WHERE id=? AND aula_id=? AND estado='ACTIVA' FOR UPDATE
                """, Long.class, matricula, aula);
        if (encontrada.isEmpty()) {
            throw new BusinessException("La matrícula no está activa en esta aula", HttpStatus.FORBIDDEN);
        }
    }

    @Transactional
    public List<NotaIndividual> corregir(Long aula, Long curso, Long matricula, int bimestre,
                                        Tipo tipo, int semana, BigDecimal nota, Authentication auth) {
        Long docente = esAdmin(auth) ? null : docenteAsignado(aula, curso, auth).getId();
        bloquearMatriculaActiva(aula, matricula);
        var existente = jdbc.queryForList("""
                SELECT semana FROM notas_evaluacion
                WHERE matricula_id=? AND curso_id=? AND bimestre=? AND tipo=? AND semana=? FOR UPDATE
                """, Integer.class, matricula, curso, bimestre, tipo.name(), semana);
        if (existente.isEmpty()) {
            throw new BusinessException("La evaluación ya no está registrada. Actualice la ficha.", HttpStatus.NOT_FOUND);
        }
        jdbc.update("""
                UPDATE notas_evaluacion SET nota=?
                WHERE matricula_id=? AND curso_id=? AND bimestre=? AND tipo=? AND semana=?
                """, nota, matricula, curso, bimestre, tipo.name(), semana);
        actualizarPromedio(matricula, curso, bimestre, docente, aula);
        return consultarAlumno(aula, curso, matricula, auth);
    }

    @Transactional(readOnly = true)
    public List<NotaIndividual> consultarAlumno(Long aula, Long curso, Long matricula, Authentication auth) {
        if (!esAdmin(auth)) {
            docenteAsignado(aula, curso, auth);
        }
        return jdbc.query("""
                SELECT e.bimestre, e.tipo, e.semana, e.nota FROM notas_evaluacion e
                JOIN matriculas m ON m.id=e.matricula_id
                WHERE e.matricula_id=? AND m.aula_id=? AND e.curso_id=?
                ORDER BY e.bimestre, e.tipo, e.semana
                """, (rs, fila) -> new NotaIndividual(rs.getInt(1), Tipo.valueOf(rs.getString(2)),
                        rs.getInt(3), rs.getBigDecimal(4)), matricula, aula, curso);
    }

    private Docente docenteAsignado(Long aula, Long curso, Authentication auth) {
        var docente = docentes.findByUsuario_Correo(auth.getName())
                .orElseThrow(() -> new BusinessException("Su cuenta no está vinculada a un docente", HttpStatus.FORBIDDEN));
        if (!asignaciones.existsByDocente_IdAndCurso_IdAndAula_Id(docente.getId(), curso, aula)) {
            throw new BusinessException("No tiene asignado este curso en esta aula", HttpStatus.FORBIDDEN);
        }
        return docente;
    }

    private boolean esAdmin(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(rol -> "ROLE_ADMIN".equals(rol.getAuthority()));
    }

    private Planilla leerPlanilla(Long aula, Long curso, int bimestre) {
        var evaluaciones = jdbc.query("""
                SELECT e.matricula_id, e.tipo, e.semana, e.nota FROM notas_evaluacion e
                JOIN matriculas m ON m.id=e.matricula_id
                WHERE m.aula_id=? AND m.estado='ACTIVA' AND e.curso_id=? AND e.bimestre=?
                """, (rs, row) -> new Nota(rs.getLong(1), Tipo.valueOf(rs.getString(2)),
                        rs.getInt(3), rs.getBigDecimal(4)), aula, curso, bimestre);
        var promedios = jdbc.query("""
                SELECT c.matricula_id, c.nota, g.calificacion_id IS NOT NULL AS calculada
                FROM calificaciones c JOIN matriculas m ON m.id=c.matricula_id
                LEFT JOIN calificaciones_calculadas g ON g.calificacion_id=c.id
                WHERE m.aula_id=? AND m.estado='ACTIVA' AND c.curso_id=? AND c.periodo=?
                """, (rs, row) -> new Promedio(rs.getLong(1), rs.getBigDecimal(2), rs.getBoolean(3)),
                aula, curso, bimestre);
        return new Planilla(evaluaciones, promedios);
    }

    private void actualizarPromedio(Long matricula, Long curso, int bimestre, Long docente, Long aula) {
        Map<Tipo, List<BigDecimal>> grupos = jdbc.query("""
                SELECT tipo, nota FROM notas_evaluacion
                WHERE matricula_id=? AND curso_id=? AND bimestre=? AND nota IS NOT NULL FOR UPDATE
                """, (rs, row) -> Map.entry(Tipo.valueOf(rs.getString(1)), rs.getBigDecimal(2)),
                matricula, curso, bimestre).stream()
                .collect(Collectors.groupingBy(Map.Entry::getKey, () -> new EnumMap<>(Tipo.class),
                        Collectors.mapping(Map.Entry::getValue, Collectors.toList())));

        if (grupos.size() < PESOS.size()) {
            jdbc.update("""
                    UPDATE calificaciones c JOIN calificaciones_calculadas g ON g.calificacion_id=c.id
                    SET c.nota=g.nota_anterior
                    WHERE c.matricula_id=? AND c.curso_id=? AND c.periodo=? AND g.nota_anterior IS NOT NULL
                    """, matricula, curso, bimestre);
            jdbc.update("""
                    DELETE c FROM calificaciones c JOIN calificaciones_calculadas g ON g.calificacion_id=c.id
                    WHERE c.matricula_id=? AND c.curso_id=? AND c.periodo=? AND g.nota_anterior IS NULL
                    """, matricula, curso, bimestre);
            jdbc.update("""
                    DELETE g FROM calificaciones_calculadas g JOIN calificaciones c ON g.calificacion_id=c.id
                    WHERE c.matricula_id=? AND c.curso_id=? AND c.periodo=?
                    """, matricula, curso, bimestre);
            return;
        }

        int divisorComun = grupos.values().stream().mapToInt(List::size).reduce(1, (a, b) -> a * b);
        BigDecimal total = BigDecimal.ZERO;
        for (var entrada : grupos.entrySet()) {
            var notas = entrada.getValue();
            BigDecimal suma = notas.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            total = total.add(suma.multiply(BigDecimal.valueOf((long) PESOS.get(entrada.getKey())
                    * (divisorComun / notas.size()))));
        }
        BigDecimal promedio = total.divide(BigDecimal.valueOf(100L * divisorComun), 2, RoundingMode.HALF_UP);
        if (docente == null) {
            docente = jdbc.queryForList("""
                    SELECT docente_id FROM calificaciones WHERE matricula_id=? AND curso_id=? AND periodo=? FOR UPDATE
                    """, Long.class, matricula, curso, bimestre).stream().findFirst()
                    .orElseGet(() -> docenteParaPromedio(aula, curso));
        }

        jdbc.update("""
                INSERT IGNORE INTO calificaciones_calculadas (calificacion_id, nota_anterior)
                SELECT id, nota FROM calificaciones WHERE matricula_id=? AND curso_id=? AND periodo=?
                """, matricula, curso, bimestre);
        jdbc.update("""
                INSERT INTO calificaciones (matricula_id, curso_id, periodo, docente_id, nota)
                VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE nota=?
                """, matricula, curso, bimestre, docente, promedio, promedio);
        jdbc.update("""
                INSERT IGNORE INTO calificaciones_calculadas (calificacion_id)
                SELECT id FROM calificaciones WHERE matricula_id=? AND curso_id=? AND periodo=?
                """, matricula, curso, bimestre);
    }

    private Long docenteParaPromedio(Long aula, Long curso) {
        var asignados = asignaciones.findByAula_Id(aula).stream()
                .filter(a -> a.getCurso().getId().equals(curso))
                .map(a -> a.getDocente().getId()).distinct().toList();
        if (asignados.size() != 1) {
            throw new BusinessException("La nota debe cerrarla un docente asignado al curso");
        }
        return asignados.get(0);
    }
}
