package pe.edu.colegio.intranet.auth;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

/** Envía los correos de la intranet (por ahora, el de recuperación de contraseña). */
@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final String remitente;

    public EmailService(JavaMailSender mailSender,
                        @Value("${app.mail.from}") String remitente) {
        this.mailSender = mailSender;
        this.remitente = remitente;
    }

    public void enviarRecuperacionPassword(String destino, String nombre, String enlace) {
        try {
            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");
            helper.setFrom(remitente);
            helper.setTo(destino);
            helper.setSubject("Recuperación de contraseña - Intranet Académica");
            helper.setText(textoPlano(nombre, enlace), textoHtml(nombre, enlace));
            mailSender.send(mensaje);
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
