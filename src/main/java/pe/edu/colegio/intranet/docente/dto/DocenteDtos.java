package pe.edu.colegio.intranet.docente.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class DocenteDtos {

    private DocenteDtos() {
    }

    public record DocenteRequest(
            @NotNull Long usuarioId,
            @NotBlank @Size(max = 20) String codigoDocente,
            @Size(max = 100) String especialidad,
            @Size(max = 25) String telefono) {
    }

    public record DocenteResponse(
            Long id,
            Long usuarioId,
            String codigoDocente,
            String nombres,
            String apellidos,
            String correo,
            String especialidad,
            String telefono) {
    }
}
