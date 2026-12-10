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

    public void enviarBoletaPago(String destino, String nombreDestino, String alumno,
                                 String concepto, String monto, String metodo,
                                 String nroOperacion, String fecha) {
        try {
            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");
            helper.setFrom(remitente);
            helper.setTo(destino);
            helper.setSubject("Boleta de pago - Intranet Académica");
            helper.setText(
                    textoPlanoBoleta(nombreDestino, alumno, concepto, monto, metodo, nroOperacion, fecha),
                    textoHtmlBoleta(nombreDestino, alumno, concepto, monto, metodo, nroOperacion, fecha));
            mailSender.send(mensaje);
        } catch (MessagingException ex) {
            throw new IllegalStateException("No se pudo construir la boleta de pago", ex);
        }
    }

    private String textoPlanoBoleta(String nombre, String alumno, String concepto, String monto,
                                    String metodo, String nroOperacion, String fecha) {
        return "Hola " + nombre + ",\n\n"
                + "Gracias por tu pago. Aquí está tu boleta:\n\n"
                + "Alumno: " + alumno + "\n"
                + "Concepto: " + concepto + "\n"
                + "Monto: " + monto + "\n"
                + "Método: " + metodo + "\n"
                + "N° operación: " + nroOperacion + "\n"
                + "Fecha: " + fecha + "\n\n"
                + "I.E. N.° 80892 \"Santa Rosa de Lima\"";
    }

    private String textoHtmlBoleta(String nombre, String alumno, String concepto, String monto,
                                   String metodo, String nroOperacion, String fecha) {
        return """
                <div style="font-family:Segoe UI,Arial,sans-serif;background:#f4f6f9;padding:24px;">
                  <div style="max-width:520px;margin:0 auto;background:#ffffff;border-radius:12px;overflow:hidden;
                              box-shadow:0 4px 16px rgba(0,0,0,0.08);">
                    <div style="background:#9e1b1b;color:#ffffff;padding:24px;text-align:center;">
                      <h2 style="margin:0;font-size:20px;">Boleta de Pago</h2>
                      <p style="margin:4px 0 0;font-size:13px;opacity:0.85;">I.E. N.° 80892 "Santa Rosa de Lima"</p>
                    </div>
                    <div style="padding:28px;color:#333333;font-size:15px;line-height:1.6;">
                      <p>Hola <strong>%s</strong>,</p>
                      <p>Gracias por tu pago. Estos son los datos de tu boleta:</p>
                      <table style="width:100%%;border-collapse:collapse;margin-top:12px;font-size:14px;">
                        <tr><td style="padding:8px 0;color:#777777;">Alumno</td><td style="padding:8px 0;text-align:right;font-weight:600;">%s</td></tr>
                        <tr><td style="padding:8px 0;color:#777777;border-top:1px solid #eeeeee;">Concepto</td><td style="padding:8px 0;text-align:right;font-weight:600;border-top:1px solid #eeeeee;">%s</td></tr>
                        <tr><td style="padding:8px 0;color:#777777;border-top:1px solid #eeeeee;">Monto</td><td style="padding:8px 0;text-align:right;font-weight:700;color:#9e1b1b;border-top:1px solid #eeeeee;">%s</td></tr>
                        <tr><td style="padding:8px 0;color:#777777;border-top:1px solid #eeeeee;">Método</td><td style="padding:8px 0;text-align:right;border-top:1px solid #eeeeee;">%s</td></tr>
                        <tr><td style="padding:8px 0;color:#777777;border-top:1px solid #eeeeee;">N° operación</td><td style="padding:8px 0;text-align:right;border-top:1px solid #eeeeee;">%s</td></tr>
                        <tr><td style="padding:8px 0;color:#777777;border-top:1px solid #eeeeee;">Fecha</td><td style="padding:8px 0;text-align:right;border-top:1px solid #eeeeee;">%s</td></tr>
                      </table>
                      <p style="font-size:13px;color:#777777;margin-top:20px;">
                        Si tienes alguna consulta, comunícate con la institución.
                      </p>
                    </div>
                  </div>
                </div>
                """.formatted(nombre, alumno, concepto, monto, metodo, nroOperacion, fecha);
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
