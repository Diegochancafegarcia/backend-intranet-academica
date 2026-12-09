package pe.edu.colegio.intranet.academico.dto;

import java.time.LocalTime;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public final class HorarioDtos {
    private HorarioDtos() {
    }

    public record BloqueRequest(@NotNull Long asignacionId, @NotNull @Min(1) @Max(5) Integer dia,
                                @NotNull LocalTime inicio, @NotNull LocalTime fin) {
    }

    public record TramoOcupado(LocalTime inicio, LocalTime fin) {
    }

    public record PausaHorario(String nombre, LocalTime inicio, LocalTime fin) {
    }

    public record BloqueResponse(Long id, Long asignacionId, int dia, LocalTime inicio, LocalTime fin,
                                 Long cursoId, Long docenteId, String curso, String docente, String aula) {
    }
}
