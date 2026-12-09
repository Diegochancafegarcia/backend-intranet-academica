-- ---------------------------------------------------------------------
--  Recuperación de contraseña (ejecutar si la base ya existe)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS password_reset_tokens (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  token       VARCHAR(100) NOT NULL,
  usuario_id  BIGINT       NOT NULL,
  expira_en   TIMESTAMP    NOT NULL,
  usado       BOOLEAN      NOT NULL DEFAULT FALSE,
  creado_en   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_password_reset_token (token),
  KEY idx_password_reset_usuario (usuario_id),
  CONSTRAINT fk_password_reset_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE
) ENGINE=InnoDB;
