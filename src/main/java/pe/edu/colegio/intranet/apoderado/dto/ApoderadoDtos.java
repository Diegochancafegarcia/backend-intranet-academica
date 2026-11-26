package pe.edu.colegio.intranet.apoderado.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class ApoderadoDtos {

    private ApoderadoDtos() {
    }

    public record ApoderadoRequest(
            @NotNull Long usuarioId,
            @NotBlank @Size(max = 20) String documento,
            @Size(max = 25) String telefono) {
    }

    public record ApoderadoResponse(
            Long id,
            Long usuarioId,
            String documento,
            String nombres,
            String apellidos,
            String correo,
            String telefono) {
    }
}
