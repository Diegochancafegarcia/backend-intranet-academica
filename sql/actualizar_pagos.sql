-- Módulo de pagos: matrícula + 12 pensiones por matrícula.
-- Montos fijos de prueba (S/ 1.00). periodo = 0 => matrícula; 1..12 => pensión.
USE intranet_academica;

CREATE TABLE IF NOT EXISTS pagos (
  id             BIGINT        NOT NULL AUTO_INCREMENT,
  matricula_id   BIGINT        NOT NULL,
  tipo           VARCHAR(10)   NOT NULL,
  periodo        TINYINT       NOT NULL,
  monto          DECIMAL(10,2) NOT NULL,
  metodo         VARCHAR(15)   NULL,
  estado         VARCHAR(12)   NOT NULL DEFAULT 'PENDIENTE',
  nro_operacion  VARCHAR(60)   NULL,
  fecha_pago     DATETIME      NULL,
  registrado_por BIGINT        NULL,
  creado_en      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_pagos_matricula_tipo_periodo (matricula_id, tipo, periodo),
  CONSTRAINT fk_pagos_matricula FOREIGN KEY (matricula_id) REFERENCES matriculas (id),
  CONSTRAINT fk_pagos_usuario   FOREIGN KEY (registrado_por) REFERENCES usuarios (id),
  CONSTRAINT ck_pagos_tipo    CHECK (tipo IN ('MATRICULA', 'PENSION')),
  CONSTRAINT ck_pagos_periodo CHECK (
      (tipo = 'MATRICULA' AND periodo = 0)
      OR (tipo = 'PENSION' AND periodo BETWEEN 1 AND 12)
  ),
  CONSTRAINT ck_pagos_estado  CHECK (estado IN ('PENDIENTE', 'PAGADO', 'ANULADO')),
  CONSTRAINT ck_pagos_monto   CHECK (monto >= 0)
) ENGINE=InnoDB;
