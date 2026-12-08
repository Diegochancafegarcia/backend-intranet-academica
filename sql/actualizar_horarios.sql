USE intranet_academica;

CREATE TABLE IF NOT EXISTS bloques_horario (
  id BIGINT NOT NULL AUTO_INCREMENT,
  asignacion_id BIGINT NOT NULL,
  dia TINYINT NOT NULL,
  inicio TIME NOT NULL,
  fin TIME NOT NULL,
  PRIMARY KEY (id),
  KEY idx_horario_asignacion (asignacion_id, dia, inicio),
  CONSTRAINT fk_horario_asignacion FOREIGN KEY (asignacion_id) REFERENCES asignaciones_docentes (id),
  CONSTRAINT ck_horario_dia CHECK (dia BETWEEN 1 AND 5),
  CONSTRAINT ck_horario_horas CHECK (inicio < fin)
) ENGINE=InnoDB;
