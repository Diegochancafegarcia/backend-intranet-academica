package pe.edu.colegio.intranet.calificacion;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import pe.edu.colegio.intranet.security.Acceso;

@RestController
@RequestMapping("/api/v1/aulas/{aulaId}/cursos/{cursoId}/evaluaciones/{bimestre}")
@PreAuthorize(Acceso.DOCENTE)
public class EvaluacionController {

    private final EvaluacionService evaluaciones;

    public EvaluacionController(EvaluacionService evaluaciones) {
        this.evaluaciones = evaluaciones;
    }

    public enum Tipo { PRACTICA, PARTICIPACION, MENSUAL, BIMESTRAL }

    public enum Estado { PENDIENTE, AUSENTE, CALIFICADA }

    public record Marca(@NotNull Long matriculaId, @NotNull Estado estado,
                        @DecimalMin("0") @DecimalMax("20") @Digits(integer = 2, fraction = 2) BigDecimal nota) {}

    public record Guardar(@NotNull Tipo tipo, int semana,
                          @NotEmpty @Size(max = 500) List<@NotNull @Valid Marca> marcas) {}

    public record Nota(Long matriculaId, Tipo tipo, int semana, BigDecimal nota) {}

    public record Promedio(Long matriculaId, BigDecimal nota, boolean calculada) {}

    public record Planilla(List<Nota> evaluaciones, List<Promedio> promedios) {}

    @GetMapping
    public Planilla consultar(@PathVariable Long aulaId, @PathVariable Long cursoId,
                              @PathVariable int bimestre, Authentication auth) {
        return evaluaciones.consultar(aulaId, cursoId, bimestre, auth);
    }

    @PutMapping
    public Planilla guardar(@PathVariable Long aulaId, @PathVariable Long cursoId, @PathVariable int bimestre,
                            @Valid @RequestBody Guardar datos, Authentication auth) {
        return evaluaciones.guardar(aulaId, cursoId, bimestre, datos, auth);
    }
}
