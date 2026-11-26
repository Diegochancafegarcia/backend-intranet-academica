package pe.edu.colegio.intranet.alumno.dto;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import pe.edu.colegio.intranet.alumno.EstadoAlumno;
import pe.edu.colegio.intranet.alumno.Sexo;

public final class AlumnoDtos {

    private AlumnoDtos() {
    }

    public record AlumnoRequest(
            @NotBlank @Size(max = 20) String codigoAlumno,
            @NotBlank @Size(max = 100) String nombres,
            @NotBlank @Size(max = 120) String apellidos,
            @NotNull @Past LocalDate fechaNacimiento,
            @NotNull Sexo sexo) {
    }

    public record ApoderadoResumen(
            Long apoderadoId,
            String nombreCompleto,
            String parentesco,
            boolean contactoPrincipal) {
    }

    public record AlumnoResponse(
            Long id,
            String codigoAlumno,
            String nombres,
            String apellidos,
            LocalDate fechaNacimiento,
            Sexo sexo,
            EstadoAlumno estado,
            List<ApoderadoResumen> apoderados) {
    }

    public record VincularApoderadoRequest(
            @NotNull Long apoderadoId,
            @NotBlank @Size(max = 40) String parentesco,
            boolean contactoPrincipal) {
    }
}
