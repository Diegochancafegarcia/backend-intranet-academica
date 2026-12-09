package pe.edu.colegio.intranet.auth;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.colegio.intranet.usuario.Usuario;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    Optional<PasswordResetToken> findByToken(String token);

    void deleteByUsuario(Usuario usuario);
}
