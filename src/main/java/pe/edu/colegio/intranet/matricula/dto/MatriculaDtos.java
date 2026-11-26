package pe.edu.colegio.intranet.matricula.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;

import pe.edu.colegio.intranet.matricula.EstadoMatricula;

public final class MatriculaDtos {

    private MatriculaDtos() {
    }

    /** Si no se envía fechaMatricula se usa la fecha actual. */
    public record MatriculaRequest(
            @NotNull Long alumnoId,
            @NotNull Long aulaId,
            LocalDate fechaMatricula) {
    }

    public record MatriculaResponse(
            Long id,
            Long alumnoId,
            String codigoAlumno,
            String alumno,
            Long aulaId,
            String grado,
            String seccion,
            Integer anio,
            LocalDate fechaMatricula,
            EstadoMatricula estado) {
    }
}
