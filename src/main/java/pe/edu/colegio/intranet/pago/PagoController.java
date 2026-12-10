package pe.edu.colegio.intranet.pago;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import pe.edu.colegio.intranet.pago.dto.PagoDtos.EstadoCuentaResponse;
import pe.edu.colegio.intranet.pago.dto.PagoDtos.PagoRequest;
import pe.edu.colegio.intranet.pago.dto.PagoDtos.PagoResponse;
import pe.edu.colegio.intranet.security.Acceso;

/** Pagos de una matrícula: la matrícula y sus 10 pensiones (cuotas). */
@RestController
@RequestMapping("/api/v1/matriculas/{matriculaId}/pagos")
public class PagoController {

    private final PagoService pagoService;

    public PagoController(PagoService pagoService) {
        this.pagoService = pagoService;
    }

    @GetMapping
    @PreAuthorize(Acceso.TODOS)
    public EstadoCuentaResponse estadoCuenta(@PathVariable Long matriculaId, Authentication auth) {
        return pagoService.estadoCuenta(matriculaId, auth);
    }

    @PostMapping
    @PreAuthorize(Acceso.APODERADO)
    public ResponseEntity<PagoResponse> pagar(@PathVariable Long matriculaId,
                                              @Valid @RequestBody PagoRequest request,
                                              Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(pagoService.registrarPago(matriculaId, request, auth));
    }
}
