package pe.edu.colegio.intranet.auth;

import java.util.List;
import java.util.Map;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * Envía los correos de la intranet (por ahora, el de recuperación de contraseña).
 *
 * En local usa SMTP (Gmail). En Railway el SMTP saliente está bloqueado en los
 * planes Free/Trial/Hobby, así que si existe RESEND_API_KEY se usa la API HTTPS
 * de Resend, que funciona en cualquier plan.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final String ASUNTO = "Recuperación de contraseña - Intranet Académica";

    private final JavaMailSender mailSender;
    private final String remitenteSmtp;
    private final String remitenteResend;
    private final String resendApiKey;
    private final RestClient resendClient;

    public EmailService(JavaMailSender mailSender,
                        @Value("${app.mail.from}") String remitenteSmtp,
                        @Value("${app.mail.resend.from:onboarding@resend.dev}") String remitenteResend,
                        @Value("${app.mail.resend.api-key:}") String resendApiKey) {
        this.mailSender = mailSender;
        this.remitenteSmtp = remitenteSmtp;
        this.remitenteResend = remitenteResend;
        this.resendApiKey = resendApiKey;
        this.resendClient = RestClient.builder().baseUrl("https://api.resend.com").build();
    }

    public void enviarRecuperacionPassword(String destino, String nombre, String enlace) {
        if (resendApiKey != null && !resendApiKey.isBlank()) {
            enviarConResend(destino, nombre, enlace);
        } else {
            enviarConSmtp(destino, nombre, enlace);
        }
    }

    private void enviarConResend(String destino, String nombre, String enlace) {
        Map<String, Object> cuerpo = Map.of(
                "from", remitenteResend,
                "to", List.of(destino),
                "subject", ASUNTO,
                "html", textoHtml(nombre, enlace),
                "text", textoPlano(nombre, enlace));
        try {
            resendClient.post()
                    .uri("/emails")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + resendApiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(cuerpo)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Correo de recuperación enviado por Resend a {}", destino);
        } catch (RestClientResponseException ex) {
            log.error("Resend rechazó el correo a {}: {} {}", destino,
                    ex.getStatusCode(), ex.getResponseBodyAsString());
            throw new IllegalStateException("Resend rechazó el correo de recuperación", ex);
        }
    }

    private void enviarConSmtp(String destino, String nombre, String enlace) {
        try {
            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");
            helper.setFrom(remitenteSmtp);
            helper.setTo(destino);
            helper.setSubject(ASUNTO);
            helper.setText(textoPlano(nombre, enlace), textoHtml(nombre, enlace));
            mailSender.send(mensaje);
            log.info("Correo de recuperación enviado por SMTP a {}", destino);
        } catch (MessagingException ex) {
            throw new IllegalStateException("No se pudo construir el correo de recuperación", ex);
        }
    }

    private String textoPlano(String nombre, String enlace) {
        return "Hola " + nombre + ",\n\n"
                + "Recibimos una solicitud para restablecer la contraseña de tu cuenta en la Intranet Académica.\n"
                + "Abre el siguiente enlace para crear una nueva contraseña:\n\n"
                + enlace + "\n\n"
                + "Si no solicitaste este cambio, puedes ignorar este mensaje. El enlace caduca pronto.\n\n"
                + "I.E. N.° 80892 \"Santa Rosa de Lima\"";
    }

    private String textoHtml(String nombre, String enlace) {
        return """
                <div style="font-family:Segoe UI,Arial,sans-serif;background:#f4f6f9;padding:24px;">
                  <div style="max-width:520px;margin:0 auto;background:#ffffff;border-radius:12px;overflow:hidden;
                              box-shadow:0 4px 16px rgba(0,0,0,0.08);">
                    <div style="background:#0d6efd;color:#ffffff;padding:24px;text-align:center;">
                      <h2 style="margin:0;font-size:20px;">Intranet Académica</h2>
                      <p style="margin:4px 0 0;font-size:13px;opacity:0.85;">I.E. N.° 80892 "Santa Rosa de Lima"</p>
                    </div>
                    <div style="padding:28px;color:#333333;font-size:15px;line-height:1.6;">
                      <p>Hola <strong>%s</strong>,</p>
                      <p>Recibimos una solicitud para restablecer la contraseña de tu cuenta.</p>
                      <p>Pulsa el siguiente botón para crear una nueva contraseña:</p>
                      <p style="text-align:center;margin:28px 0;">
                        <a href="%s" style="background:#0d6efd;color:#ffffff;text-decoration:none;
                           padding:12px 28px;border-radius:8px;font-weight:600;display:inline-block;">
                          Restablecer contraseña
                        </a>
                      </p>
                      <p style="font-size:13px;color:#777777;">
                        Si el botón no funciona, copia y pega este enlace en tu navegador:<br>
                        <a href="%s" style="color:#0d6efd;word-break:break-all;">%s</a>
                      </p>
                      <p style="font-size:13px;color:#777777;">
                        Si no solicitaste este cambio, ignora este mensaje. El enlace caducará pronto.
                      </p>
                    </div>
                  </div>
                </div>
                """.formatted(nombre, enlace, enlace, enlace);
    }
}
