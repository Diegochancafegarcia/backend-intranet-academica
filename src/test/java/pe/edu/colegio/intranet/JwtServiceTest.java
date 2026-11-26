package pe.edu.colegio.intranet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import io.jsonwebtoken.JwtException;

import pe.edu.colegio.intranet.security.JwtService;

class JwtServiceTest {

    private static final String SECRET = Base64.getEncoder()
            .encodeToString("clave-de-prueba-con-mas-de-32-bytes-1234567890".getBytes(StandardCharsets.UTF_8));

    private final UserDetails user = User.withUsername("docente@colegio.edu.pe")
            .password("no-importa")
            .authorities("ROLE_DOCENTE")
            .build();

    @Test
    void generaYValidaUnToken() {
        JwtService jwt = new JwtService(SECRET, 60_000);
        String token = jwt.generarToken(user);

        assertThat(jwt.extraerCorreo(token)).isEqualTo("docente@colegio.edu.pe");
        assertThat(jwt.esValido(token, user)).isTrue();
    }

    @Test
    void rechazaUnTokenManipulado() {
        JwtService jwt = new JwtService(SECRET, 60_000);
        String token = jwt.generarToken(user) + "x";

        assertThatThrownBy(() -> jwt.extraerCorreo(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void rechazaUnTokenExpirado() {
        JwtService jwt = new JwtService(SECRET, -1_000);
        String token = jwt.generarToken(user);

        assertThatThrownBy(() -> jwt.extraerCorreo(token)).isInstanceOf(JwtException.class);
    }
}
