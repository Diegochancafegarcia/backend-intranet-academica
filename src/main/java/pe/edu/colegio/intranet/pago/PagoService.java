package pe.edu.colegio.intranet.pago;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.colegio.intranet.alumno.Alumno;
import pe.edu.colegio.intranet.alumno.AlumnoService;
import pe.edu.colegio.intranet.auth.EmailService;
import pe.edu.colegio.intranet.matricula.Matricula;
import pe.edu.colegio.intranet.matricula.MatriculaRepository;
import pe.edu.colegio.intranet.pago.dto.PagoDtos.EstadoCuentaResponse;
import pe.edu.colegio.intranet.pago.dto.PagoDtos.PagoReporteResponse;
import pe.edu.colegio.intranet.pago.dto.PagoDtos.PagoRequest;
import pe.edu.colegio.intranet.pago.dto.PagoDtos.PagoResponse;
import pe.edu.colegio.intranet.shared.exception.BusinessException;
import pe.edu.colegio.intranet.shared.exception.ResourceNotFoundException;
import pe.edu.colegio.intranet.usuario.Usuario;
import pe.edu.colegio.intranet.usuario.UsuarioRepository;

@Service
@Transactional(readOnly = true)
public class PagoService {

    private static final Logger log = LoggerFactory.getLogger(PagoService.class);
    private static final DateTimeFormatter FECHA_BOLETA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /** Montos oficiales: matrícula y cada pensión (cuota). */
    private static final BigDecimal MONTO_MATRICULA = new BigDecimal("380.00");
    private static final BigDecimal MONTO_PENSION = new BigDecimal("550.00");
    private static final int TOTAL_PENSIONES = 10;
    private static final int PERIODO_MATRICULA = 0;

    private final PagoRepository pagoRepository;
    private final MatriculaRepository matriculaRepository;
    private final UsuarioRepository usuarioRepository;
    private final AlumnoService alumnoService;
    private final EmailService emailService;

    public PagoService(PagoRepository pagoRepository, MatriculaRepository matriculaRepository,
                       UsuarioRepository usuarioRepository, AlumnoService alumnoService,
                       EmailService emailService) {
        this.pagoRepository = pagoRepository;
        this.matriculaRepository = matriculaRepository;
        this.usuarioRepository = usuarioRepository;
        this.alumnoService = alumnoService;
        this.emailService = emailService;
    }

    /** Estado de cuenta: matrícula + 10 pensiones. Genera los cobros si aún no existen. */
    @Transactional
    public EstadoCuentaResponse estadoCuenta(Long matriculaId, Authentication auth) {
        Matricula matricula = buscarMatricula(matriculaId);
        alumnoService.verificarAcceso(matricula.getAlumno().getId(), auth);
        generarSiFalta(matricula);

        List<Pago> pagos = pagoRepository.findByMatricula_IdOrderByTipoAscPeriodoAsc(matriculaId);
        BigDecimal totalPagado = pagos.stream()
                .filter(p -> p.getEstado() == EstadoPago.PAGADO)
                .map(Pago::getMonto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal total = MONTO_MATRICULA.add(MONTO_PENSION.multiply(BigDecimal.valueOf(TOTAL_PENSIONES)));
        BigDecimal totalPendiente = total.subtract(totalPagado);
        boolean matriculaPagada = pagos.stream()
                .anyMatch(p -> p.getTipo() == TipoPago.MATRICULA && p.getEstado() == EstadoPago.PAGADO);
        int pensionesPagadas = (int) pagos.stream()
                .filter(p -> p.getTipo() == TipoPago.PENSION && p.getEstado() == EstadoPago.PAGADO)
                .count();

        Alumno a = matricula.getAlumno();
        return new EstadoCuentaResponse(matriculaId, a.getNombres() + " " + a.getApellidos(),
                MONTO_MATRICULA, MONTO_PENSION, totalPagado, totalPendiente, matriculaPagada,
                pensionesPagadas, TOTAL_PENSIONES, pagos.stream().map(this::toResponse).toList());
    }

    /** Registra el pago. Una pensión solo se puede pagar si la matrícula ya está pagada. */
    @Transactional
    public PagoResponse registrarPago(Long matriculaId, PagoRequest r, Authentication auth) {
        Matricula matricula = buscarMatricula(matriculaId);
        alumnoService.verificarAcceso(matricula.getAlumno().getId(), auth);
        generarSiFalta(matricula);

        int periodo = periodoDe(r);
        Pago pago = pagoRepository.findByMatricula_IdAndTipoAndPeriodo(matriculaId, r.tipo(), periodo)
                .orElseThrow(() -> new ResourceNotFoundException("Cobro", matriculaId));
        if (pago.getEstado() == EstadoPago.PAGADO) {
            throw new BusinessException("Ese cobro ya está pagado", HttpStatus.CONFLICT);
        }
        if (pago.getEstado() == EstadoPago.ANULADO) {
            throw new BusinessException("Ese cobro está anulado");
        }
        if (r.tipo() == TipoPago.PENSION && !matriculaPagada(matriculaId)) {
            throw new BusinessException("Primero debe pagar la matrícula para pagar las pensiones", HttpStatus.CONFLICT);
        }

        pago.setMetodo(r.metodo());
        pago.setNroOperacion(numeroOperacion(r.nroOperacion()));
        pago.setEstado(EstadoPago.PAGADO);
        pago.setFechaPago(LocalDateTime.now());
        pago.setRegistradoPor(usuarioActual(auth));
        Pago guardado = pagoRepository.save(pago);
        enviarBoleta(guardado, matricula, auth);
        return toResponse(guardado);
    }

    /** Reporte global de recaudación: todos los cobros de todas las matrículas. */
    public List<PagoReporteResponse> reporteRecaudacion() {
        List<Pago> pagos = new ArrayList<>(pagoRepository.findAll());
        pagos.sort((a, b) -> {
            int ea = a.getEstado() == EstadoPago.PAGADO ? 0 : 1;
            int eb = b.getEstado() == EstadoPago.PAGADO ? 0 : 1;
            if (ea != eb) {
                return Integer.compare(ea, eb);
            }
            return Long.compare(b.getId(), a.getId());
        });
        return pagos.stream().map(this::toReporte).toList();
    }

    /**
     * Anula (revierte) un pago registrado: el cobro vuelve a PENDIENTE y se limpian
     * método, número de operación, fecha y usuario, de modo que pueda pagarse de nuevo.
     */
    @Transactional
    public PagoReporteResponse anularPago(Long id) {
        Pago p = pagoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pago", id));
        if (p.getEstado() != EstadoPago.PAGADO) {
            throw new BusinessException("Solo se pueden anular pagos registrados (PAGADO)");
        }
        p.setEstado(EstadoPago.PENDIENTE);
        p.setMetodo(null);
        p.setNroOperacion(null);
        p.setFechaPago(null);
        p.setRegistradoPor(null);
        return toReporte(pagoRepository.save(p));
    }

    private PagoReporteResponse toReporte(Pago p) {
        Matricula m = p.getMatricula();
        Alumno a = m.getAlumno();
        String concepto = p.getTipo() == TipoPago.MATRICULA
                ? "Matrícula" : "Pensión cuota " + p.getPeriodo();
        String registrado = p.getRegistradoPor() == null ? null
                : p.getRegistradoPor().getNombres() + " " + p.getRegistradoPor().getApellidos();
        return new PagoReporteResponse(p.getId(), m.getId(), a.getCodigoAlumno(),
                a.getNombres() + " " + a.getApellidos(), m.getAula().getGrado().getNombre(),
                m.getAula().getSeccion(), p.getTipo(), p.getPeriodo(), concepto, p.getMonto(),
                p.getMetodo(), p.getEstado(), p.getNroOperacion(), p.getFechaPago(), registrado,
                p.getCreadoEn());
    }

    /** Envía la boleta al correo del apoderado; si falla el correo no se revierte el pago. */
    private void enviarBoleta(Pago pago, Matricula matricula, Authentication auth) {
        try {
            Usuario u = usuarioActual(auth);
            String destino = auth == null ? null : auth.getName();
            if (destino == null) {
                return;
            }
            String nombre = u != null ? (u.getNombres() + " " + u.getApellidos()) : "apoderado";
            Alumno a = matricula.getAlumno();
            String concepto = pago.getTipo() == TipoPago.MATRICULA
                    ? "Matrícula"
                    : "Pensión cuota " + pago.getPeriodo();
            String monto = "S/ " + pago.getMonto().setScale(2).toPlainString();
            String metodo = pago.getMetodo() == null ? "-" : pago.getMetodo().name();
            String nroOperacion = pago.getNroOperacion() == null ? "-" : pago.getNroOperacion();
            String fecha = pago.getFechaPago() == null ? "-" : pago.getFechaPago().format(FECHA_BOLETA);
            emailService.enviarBoletaPago(destino, nombre, a.getNombres() + " " + a.getApellidos(),
                    concepto, monto, metodo, nroOperacion, fecha);
        } catch (RuntimeException ex) {
            log.error("No se pudo enviar la boleta a {}: {}",
                    auth == null ? "-" : auth.getName(), ex.getMessage());
        }
    }

    /** Devuelve el N° de operación indicado o genera uno automáticamente (siempre hay número). */
    private String numeroOperacion(String indicado) {
        if (indicado != null && !indicado.isBlank()) {
            return indicado.trim();
        }
        String marca = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int aleatorio = ThreadLocalRandom.current().nextInt(1000, 10000);
        return "OP-" + marca + "-" + aleatorio;
    }

    private boolean matriculaPagada(Long matriculaId) {
        return pagoRepository.findByMatricula_IdAndTipoAndPeriodo(matriculaId, TipoPago.MATRICULA, PERIODO_MATRICULA)
                .map(p -> p.getEstado() == EstadoPago.PAGADO)
                .orElse(false);
    }

    private int periodoDe(PagoRequest r) {
        if (r.tipo() == TipoPago.MATRICULA) {
            return PERIODO_MATRICULA;
        }
        Integer periodo = r.periodo();
        if (periodo == null || periodo < 1 || periodo > TOTAL_PENSIONES) {
            throw new BusinessException("La pensión debe indicar una cuota entre 1 y " + TOTAL_PENSIONES);
        }
        return periodo;
    }

    /** Crea los 11 cobros (matrícula + 10 pensiones) una sola vez por matrícula. */
    private void generarSiFalta(Matricula matricula) {
        if (pagoRepository.existsByMatricula_Id(matricula.getId())) {
            return;
        }
        List<Pago> nuevos = new ArrayList<>(1 + TOTAL_PENSIONES);
        nuevos.add(nuevoCobro(matricula, TipoPago.MATRICULA, PERIODO_MATRICULA));
        for (int mes = 1; mes <= TOTAL_PENSIONES; mes++) {
            nuevos.add(nuevoCobro(matricula, TipoPago.PENSION, mes));
        }
        pagoRepository.saveAll(nuevos);
    }

    private Pago nuevoCobro(Matricula matricula, TipoPago tipo, int periodo) {
        Pago p = new Pago();
        p.setMatricula(matricula);
        p.setTipo(tipo);
        p.setPeriodo(periodo);
        p.setMonto(tipo == TipoPago.MATRICULA ? MONTO_MATRICULA : MONTO_PENSION);
        p.setEstado(EstadoPago.PENDIENTE);
        return p;
    }

    private Matricula buscarMatricula(Long matriculaId) {
        return matriculaRepository.findById(matriculaId)
                .orElseThrow(() -> new ResourceNotFoundException("Matrícula", matriculaId));
    }

    private Usuario usuarioActual(Authentication auth) {
        return auth == null ? null : usuarioRepository.findByCorreo(auth.getName()).orElse(null);
    }

    private PagoResponse toResponse(Pago p) {
        return new PagoResponse(p.getId(), p.getTipo(), p.getPeriodo(), p.getMonto(),
                p.getMetodo(), p.getEstado(), p.getNroOperacion(), p.getFechaPago());
    }
}
