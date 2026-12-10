package pe.edu.colegio.intranet.pago;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import pe.edu.colegio.intranet.pago.dto.PagoDtos.PagoReporteResponse;
import pe.edu.colegio.intranet.security.Acceso;

/** Reporte global de recaudación y anulación de pagos (ADMIN / DIRECTOR). */
@RestController
@RequestMapping("/api/v1/pagos")
public class PagoReporteController {

    private final PagoService pagoService;

    public PagoReporteController(PagoService pagoService) {
        this.pagoService = pagoService;
    }

    @GetMapping
    @PreAuthorize(Acceso.ADMIN_DIRECTOR)
    public List<PagoReporteResponse> reporte() {
        return pagoService.reporteRecaudacion();
    }

    @PatchMapping("/{id}/anular")
    @PreAuthorize(Acceso.ADMIN)
    public PagoReporteResponse anular(@PathVariable Long id) {
        return pagoService.anularPago(id);
    }
}
