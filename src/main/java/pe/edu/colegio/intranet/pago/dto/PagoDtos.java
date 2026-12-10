package pe.edu.colegio.intranet.pago.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import pe.edu.colegio.intranet.pago.EstadoPago;
import pe.edu.colegio.intranet.pago.MetodoPago;
import pe.edu.colegio.intranet.pago.TipoPago;

public final class PagoDtos {

    private PagoDtos() {
    }

    /** Para tipo MATRICULA no se envía periodo (se usa 0); para PENSION, periodo 1..10.
     *  nroOperacion es opcional: si no se envía, el servidor genera uno automáticamente. */
    public record PagoRequest(
            @NotNull TipoPago tipo,
            Integer periodo,
            @NotNull MetodoPago metodo,
            @Size(max = 60) String nroOperacion) {
    }

    public record PagoResponse(
            Long id,
            TipoPago tipo,
            Integer periodo,
            BigDecimal monto,
            MetodoPago metodo,
            EstadoPago estado,
            String nroOperacion,
            LocalDateTime fechaPago) {
    }

    public record EstadoCuentaResponse(
            Long matriculaId,
            String alumno,
            BigDecimal montoMatricula,
            BigDecimal montoPension,
            BigDecimal totalPagado,
            BigDecimal totalPendiente,
            boolean matriculaPagada,
            int pensionesPagadas,
            int totalPensiones,
            List<PagoResponse> pagos) {
    }

    /** Fila del reporte global de recaudación (todas las matrículas). */
    public record PagoReporteResponse(
            Long id,
            Long matriculaId,
            String codigoAlumno,
            String alumno,
            String grado,
            String seccion,
            TipoPago tipo,
            Integer periodo,
            String concepto,
            BigDecimal monto,
            MetodoPago metodo,
            EstadoPago estado,
            String nroOperacion,
            LocalDateTime fechaPago,
            String registradoPor,
            LocalDateTime creadoEn) {
    }
}
