package pe.edu.colegio.intranet.shared;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import pe.edu.colegio.intranet.security.Acceso;

@RestController
@RequestMapping("/api/v1/codigos-escolares")
@PreAuthorize(Acceso.ADMIN)
public class CodigoEscolarController {
    private final CodigoEscolarService codigos;

    public CodigoEscolarController(CodigoEscolarService codigos) {
        this.codigos = codigos;
    }

    public record CodigoSugerido(String codigo) {}

    @GetMapping("/{tipo}/siguiente")
    public ResponseEntity<CodigoSugerido> sugerir(@PathVariable CodigoEscolarService.Tipo tipo) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new CodigoSugerido(codigos.sugerir(tipo)));
    }
}
