package pe.edu.colegio.intranet.calificacion.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class CalificacionDtos {

    private CalificacionDtos() {
    }

    public record CalificacionRequest(
            @NotNull Long matriculaId,
            @NotNull Long cursoId,
            Long docenteId,
            @NotNull @Min(1) @Max(4) Integer periodo,
            @NotNull @DecimalMin("0.00") @DecimalMax("20.00") BigDecimal nota,
            @Size(max = 200) String observacion) {
    }

    public record CalificacionUpdateRequest(
            @NotNull @DecimalMin("0.00") @DecimalMax("20.00") BigDecimal nota,
            @Size(max = 200) String observacion) {
    }

    public record CalificacionResponse(
            Long id,
            Long matriculaId,
            Long alumnoId,
            String codigoAlumno,
            Long cursoId,
            String curso,
            Integer periodo,
            BigDecimal nota,
            String observacion,
            String docente) {
    }
}
