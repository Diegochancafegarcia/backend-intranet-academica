package pe.edu.colegio.intranet.asistencia.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import pe.edu.colegio.intranet.asistencia.EstadoAsistencia;
import pe.edu.colegio.intranet.asistencia.EstadoJustificacion;

public final class AsistenciaDtos {

    private AsistenciaDtos() {
    }

    public record AsistenciaRequest(
            @NotNull Long matriculaId,
            @NotNull LocalDate fecha,
            @NotNull EstadoAsistencia estado,
            @Size(max = 200) String observacion) {
    }

    public record AsistenciaUpdateRequest(
            @NotNull EstadoAsistencia estado,
            @Size(max = 200) String observacion) {
    }

    public record JustificacionRequest(@NotBlank @Size(max = 500) String motivo) {
    }

    public record RevisionJustificacionRequest(@NotNull Boolean aceptada) {
    }

    public record AsistenciaResponse(
            Long id,
            Long matriculaId,
            String codigoAlumno,
            String alumno,
            LocalDate fecha,
            EstadoAsistencia estado,
            String observacion,
            String motivoJustificacion,
            EstadoJustificacion estadoJustificacion) {
    }
}
