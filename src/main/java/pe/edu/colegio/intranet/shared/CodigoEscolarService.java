package pe.edu.colegio.intranet.shared;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.colegio.intranet.shared.exception.BusinessException;

@Service
public class CodigoEscolarService {
    public enum Tipo {
        ALUMNO("AL", "alumnos", "codigo_alumno"),
        DOCENTE("DOC", "docentes", "codigo_docente");

        private final String sigla;
        private final String tabla;
        private final String columna;

        Tipo(String sigla, String tabla, String columna) {
            this.sigla = sigla;
            this.tabla = tabla;
            this.columna = columna;
        }
    }

    private final JdbcTemplate jdbc;

    public CodigoEscolarService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public String sugerir(Tipo tipo) {
        String prefijo = prefijo(tipo);
        return formatear(prefijo, Math.max(maximoExistente(tipo, prefijo), ultimoReservado(prefijo)) + 1);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public String asignar(Tipo tipo) {
        String prefijo = prefijo(tipo);
        long existente = maximoExistente(tipo, prefijo);
        jdbc.update("""
                INSERT INTO secuencias_codigos_escolares (prefijo, ultimo) VALUES (?, ?)
                ON DUPLICATE KEY UPDATE ultimo=GREATEST(ultimo, ?) + 1
                """, prefijo, existente + 1, existente);
        return formatear(prefijo, ultimoReservado(prefijo));
    }

    private long maximoExistente(Tipo tipo, String prefijo) {
        // La tabla y la columna se toman exclusivamente del enum.
        String consulta = """
                SELECT COALESCE(MAX(CAST(SUBSTRING_INDEX(%1$s, '-', -1) AS UNSIGNED)), 0)
                FROM %2$s WHERE %1$s REGEXP ?
                """.formatted(tipo.columna, tipo.tabla);
        return jdbc.queryForObject(consulta, Long.class, "^" + prefijo + "[0-9]+$");
    }

    private long ultimoReservado(String prefijo) {
        return jdbc.queryForObject("""
                SELECT COALESCE(MAX(ultimo), 0) FROM secuencias_codigos_escolares WHERE prefijo=?
                """, Long.class, prefijo);
    }

    private String prefijo(Tipo tipo) {
        return tipo.sigla + "-" + LocalDate.now(ZoneId.of("America/Lima")).getYear() + "-";
    }

    private String formatear(String prefijo, long numero) {
        String codigo = String.format(Locale.ROOT, "%s%03d", prefijo, numero);
        if (codigo.length() > 20) throw new BusinessException("Se agotó la numeración de códigos para este año");
        return codigo;
    }
}
