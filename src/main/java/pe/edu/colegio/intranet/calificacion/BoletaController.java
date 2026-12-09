package pe.edu.colegio.intranet.calificacion;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import pe.edu.colegio.intranet.security.Acceso;

@RestController
@RequestMapping("/api/v1/alumnos/{alumnoId}/boletas")
public class BoletaController {
    private final BoletaService boletas;

    public BoletaController(BoletaService boletas) {
        this.boletas = boletas;
    }

    public record Publicacion(@NotNull Long matriculaId, @NotNull @Min(1) @Max(4) Integer bimestre,
                              @NotNull LocalDate desde, @NotNull LocalDate hasta) {}

    public record BoletaPublicada(long matriculaId, int anio, int bimestre) {}

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','APODERADO')")
    public List<BoletaPublicada> listar(@PathVariable Long alumnoId, Authentication auth) {
        return boletas.listar(alumnoId, auth);
    }

    @PutMapping
    @PreAuthorize(Acceso.ADMIN)
    public ResponseEntity<Void> publicar(@PathVariable Long alumnoId, @Valid @RequestBody Publicacion publicacion,
                                         Authentication auth) throws IOException {
        boletas.publicar(alumnoId, publicacion, auth);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{matriculaId}/{bimestre}/pdf")
    @PreAuthorize("hasAnyRole('ADMIN','APODERADO')")
    public ResponseEntity<byte[]> descargar(@PathVariable Long alumnoId, @PathVariable Long matriculaId,
                                             @PathVariable int bimestre, Authentication auth) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"boleta-bimestre-" + bimestre + ".pdf\"")
                .body(boletas.descargar(alumnoId, matriculaId, bimestre, auth));
    }
}
