DROP DATABASE IF EXISTS intranet_academica;
CREATE DATABASE intranet_academica
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
USE intranet_academica;

CREATE TABLE roles (
  id      BIGINT       NOT NULL AUTO_INCREMENT,
  codigo  VARCHAR(30)  NOT NULL,
  nombre  VARCHAR(80)  NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_roles_codigo (codigo)
) ENGINE=InnoDB;

CREATE TABLE usuarios (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  nombres        VARCHAR(100) NOT NULL,
  apellidos      VARCHAR(120) NOT NULL,
  correo         VARCHAR(160) NOT NULL,
  password_hash  VARCHAR(255) NOT NULL,
  activo         BOOLEAN      NOT NULL DEFAULT TRUE,
  creado_en      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_usuarios_correo (correo)
) ENGINE=InnoDB;

CREATE TABLE usuario_roles (
  usuario_id  BIGINT NOT NULL,
  rol_id      BIGINT NOT NULL,
  PRIMARY KEY (usuario_id, rol_id),
  CONSTRAINT fk_usuario_roles_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id),
  CONSTRAINT fk_usuario_roles_rol     FOREIGN KEY (rol_id)     REFERENCES roles (id)
) ENGINE=InnoDB;

CREATE TABLE password_reset_tokens (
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

CREATE TABLE docentes (
  id              BIGINT       NOT NULL AUTO_INCREMENT,
  usuario_id      BIGINT       NOT NULL,
  codigo_docente  VARCHAR(20)  NOT NULL,
  especialidad    VARCHAR(100) NULL,
  telefono        VARCHAR(25)  NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_docentes_usuario (usuario_id),
  UNIQUE KEY uk_docentes_codigo (codigo_docente),
  CONSTRAINT fk_docentes_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
) ENGINE=InnoDB;

CREATE TABLE apoderados (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  usuario_id  BIGINT      NOT NULL,
  documento   VARCHAR(20) NOT NULL,
  telefono    VARCHAR(25) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_apoderados_usuario (usuario_id),
  UNIQUE KEY uk_apoderados_documento (documento),
  CONSTRAINT fk_apoderados_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
) ENGINE=InnoDB;

CREATE TABLE alumnos (
  id                BIGINT       NOT NULL AUTO_INCREMENT,
  codigo_alumno     VARCHAR(20)  NOT NULL,
  nombres           VARCHAR(100) NOT NULL,
  apellidos         VARCHAR(120) NOT NULL,
  fecha_nacimiento  DATE         NOT NULL,
  sexo              VARCHAR(10)  NOT NULL,
  estado            VARCHAR(15)  NOT NULL DEFAULT 'ACTIVO',
  PRIMARY KEY (id),
  UNIQUE KEY uk_alumnos_codigo (codigo_alumno),
  CONSTRAINT ck_alumnos_sexo   CHECK (sexo IN ('F','M','OTRO')),
  CONSTRAINT ck_alumnos_estado CHECK (estado IN ('ACTIVO','RETIRADO','EGRESADO'))
) ENGINE=InnoDB;

CREATE TABLE alumno_apoderado (
  alumno_id           BIGINT      NOT NULL,
  apoderado_id        BIGINT      NOT NULL,
  parentesco          VARCHAR(40) NOT NULL,
  contacto_principal  BOOLEAN     NOT NULL DEFAULT FALSE,
  PRIMARY KEY (alumno_id, apoderado_id),
  CONSTRAINT fk_alumno_apoderado_alumno    FOREIGN KEY (alumno_id)    REFERENCES alumnos (id),
  CONSTRAINT fk_alumno_apoderado_apoderado FOREIGN KEY (apoderado_id) REFERENCES apoderados (id)
) ENGINE=InnoDB;

CREATE TABLE anios_lectivos (
  id            BIGINT  NOT NULL AUTO_INCREMENT,
  anio          INT     NOT NULL,
  fecha_inicio  DATE    NOT NULL,
  fecha_fin     DATE    NOT NULL,
  activo        BOOLEAN NOT NULL DEFAULT FALSE,
  PRIMARY KEY (id),
  UNIQUE KEY uk_anios_lectivos_anio (anio),
  CONSTRAINT ck_anios_fechas CHECK (fecha_fin >= fecha_inicio)
) ENGINE=InnoDB;

CREATE TABLE grados (
  id      BIGINT      NOT NULL AUTO_INCREMENT,
  nombre  VARCHAR(40) NOT NULL,
  nivel   INT         NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_grados_nombre (nombre),
  UNIQUE KEY uk_grados_nivel (nivel),
  CONSTRAINT ck_grados_nivel CHECK (nivel BETWEEN 1 AND 6)
) ENGINE=InnoDB;

CREATE TABLE aulas (
  id               BIGINT     NOT NULL AUTO_INCREMENT,
  grado_id         BIGINT     NOT NULL,
  anio_lectivo_id  BIGINT     NOT NULL,
  seccion          VARCHAR(5) NOT NULL,
  capacidad        INT        NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_aulas_grado_anio_seccion (grado_id, anio_lectivo_id, seccion),
  CONSTRAINT fk_aulas_grado FOREIGN KEY (grado_id)        REFERENCES grados (id),
  CONSTRAINT fk_aulas_anio  FOREIGN KEY (anio_lectivo_id) REFERENCES anios_lectivos (id),
  CONSTRAINT ck_aulas_capacidad CHECK (capacidad > 0)
) ENGINE=InnoDB;

CREATE TABLE cursos (
  id      BIGINT       NOT NULL AUTO_INCREMENT,
  codigo  VARCHAR(20)  NOT NULL,
  nombre  VARCHAR(100) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_cursos_codigo (codigo)
) ENGINE=InnoDB;

CREATE TABLE asignaciones_docentes (
  id          BIGINT NOT NULL AUTO_INCREMENT,
  docente_id  BIGINT NOT NULL,
  curso_id    BIGINT NOT NULL,
  aula_id     BIGINT NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_asignacion (docente_id, curso_id, aula_id),
  CONSTRAINT fk_asignacion_docente FOREIGN KEY (docente_id) REFERENCES docentes (id),
  CONSTRAINT fk_asignacion_curso   FOREIGN KEY (curso_id)   REFERENCES cursos (id),
  CONSTRAINT fk_asignacion_aula    FOREIGN KEY (aula_id)    REFERENCES aulas (id)
) ENGINE=InnoDB;

CREATE TABLE matriculas (
  id               BIGINT      NOT NULL AUTO_INCREMENT,
  alumno_id        BIGINT      NOT NULL,
  aula_id          BIGINT      NOT NULL,
  fecha_matricula  DATE        NOT NULL,
  estado           VARCHAR(15) NOT NULL DEFAULT 'ACTIVA',
  PRIMARY KEY (id),
  UNIQUE KEY uk_matriculas_alumno_aula (alumno_id, aula_id),
  CONSTRAINT fk_matriculas_alumno FOREIGN KEY (alumno_id) REFERENCES alumnos (id),
  CONSTRAINT fk_matriculas_aula   FOREIGN KEY (aula_id)   REFERENCES aulas (id),
  CONSTRAINT ck_matriculas_estado CHECK (estado IN ('ACTIVA','RETIRADA'))
) ENGINE=InnoDB;

CREATE TABLE calificaciones (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  matricula_id  BIGINT       NOT NULL,
  curso_id      BIGINT       NOT NULL,
  docente_id    BIGINT       NOT NULL,
  periodo       INT          NOT NULL,
  nota          DECIMAL(4,2) NOT NULL,
  observacion   VARCHAR(200) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_calificacion (matricula_id, curso_id, periodo),
  CONSTRAINT fk_calif_matricula FOREIGN KEY (matricula_id) REFERENCES matriculas (id),
  CONSTRAINT fk_calif_curso     FOREIGN KEY (curso_id)     REFERENCES cursos (id),
  CONSTRAINT fk_calif_docente   FOREIGN KEY (docente_id)   REFERENCES docentes (id),
  CONSTRAINT ck_calif_periodo CHECK (periodo BETWEEN 1 AND 4),
  CONSTRAINT ck_calif_nota    CHECK (nota BETWEEN 0 AND 20)
) ENGINE=InnoDB;

CREATE TABLE bloques_horario (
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

CREATE TABLE asistencias (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  matricula_id  BIGINT       NOT NULL,
  fecha         DATE         NOT NULL,
  estado        VARCHAR(15)  NOT NULL,
  observacion   VARCHAR(200) NULL,
  motivo_justificacion VARCHAR(500) NULL,
  estado_justificacion VARCHAR(15) NULL,
  PRIMARY KEY (id),
  bloque_horario_id BIGINT NOT NULL DEFAULT 0,
  curso_clase   VARCHAR(100) NULL,
  inicio_clase  TIME NULL,
  fin_clase     TIME NULL,
  UNIQUE KEY uk_asistencia (matricula_id, fecha, bloque_horario_id),
  KEY idx_asistencias_fecha (fecha),
  CONSTRAINT fk_asistencia_matricula FOREIGN KEY (matricula_id) REFERENCES matriculas (id),
  CONSTRAINT ck_asistencia_estado CHECK (estado IN ('ASISTIO','TARDANZA','FALTA','JUSTIFICADA'))
) ENGINE=InnoDB;

SET @hash = '$2b$10$WzLHJPzVlltOJgf6R2Gct.cbuhJUg.F4NHGC2ASWB7gqOFmIYrZAe';

INSERT INTO roles (id, codigo, nombre) VALUES
  (1, 'ADMIN',     'Administrador'),
  (2, 'DIRECTOR',  'Director'),
  (3, 'DOCENTE',   'Docente'),
  (4, 'APODERADO', 'Padre de familia / apoderado');

INSERT INTO usuarios (id, nombres, apellidos, correo, password_hash, activo) VALUES
  (1, 'Administrador', 'del Sistema',      'admin@santarosa.edu.pe',          @hash, TRUE),
  (2, 'Roberto',       'Castillo Mendoza', 'director@santarosa.edu.pe',       @hash, TRUE),
  (3, 'LucÃ­a',         'Torres VÃ¡squez',   'lucia.torres@santarosa.edu.pe',   @hash, TRUE),
  (4, 'Carlos',        'Rojas Medina',     'carlos.rojas@santarosa.edu.pe',   @hash, TRUE),
  (5, 'Marta',         'Vega Linares',     'marta.vega@santarosa.edu.pe',     @hash, TRUE),
  (6, 'Rosa',          'Ramos de Quispe',  'rosa.quispe@correo.com',          @hash, TRUE),
  (7, 'Juan',          'Salazar Rojas',    'juan.salazar@correo.com',         @hash, TRUE),
  (8, 'Ana',           'HuamÃ¡n Paredes',   'ana.huaman@correo.com',           @hash, TRUE);

INSERT INTO usuario_roles (usuario_id, rol_id) VALUES
  (1, 1), (2, 2), (3, 3), (4, 3), (5, 3), (6, 4), (7, 4), (8, 4);

INSERT INTO docentes (id, usuario_id, codigo_docente, especialidad, telefono) VALUES
  (1, 3, 'DOC-001', 'MatemÃ¡tica y Ciencia y TecnologÃ­a', '987111222'),
  (2, 4, 'DOC-002', 'ComunicaciÃ³n y Personal Social',    '987333444'),
  (3, 5, 'DOC-003', 'EducaciÃ³n FÃ­sica y Arte',           '987555666');

INSERT INTO apoderados (id, usuario_id, documento, telefono) VALUES
  (1, 6, '45871236', '999111222'),
  (2, 7, '40125896', '999333444'),
  (3, 8, '47563214', '999555666');

INSERT INTO alumnos (id, codigo_alumno, nombres, apellidos, fecha_nacimiento, sexo, estado) VALUES
  (1, 'AL-2026-001', 'Mateo',     'Quispe Ramos',   '2019-05-14', 'M', 'ACTIVO'),
  (2, 'AL-2026-002', 'Valentina', 'Salazar Cruz',   '2019-09-02', 'F', 'ACTIVO'),
  (3, 'AL-2026-003', 'Diego',     'HuamÃ¡n Paredes', '2019-01-27', 'M', 'ACTIVO'),
  (4, 'AL-2026-004', 'Camila',    'Quispe Ramos',   '2018-07-19', 'F', 'ACTIVO'),
  (5, 'AL-2026-005', 'SebastiÃ¡n', 'Salazar Cruz',   '2018-11-05', 'M', 'ACTIVO'),
  (6, 'AL-2026-006', 'Luciana',   'HuamÃ¡n Paredes', '2018-03-30', 'F', 'ACTIVO');

INSERT INTO alumno_apoderado (alumno_id, apoderado_id, parentesco, contacto_principal) VALUES
  (1, 1, 'Madre', TRUE),
  (4, 1, 'Madre', TRUE),
  (2, 2, 'Padre', TRUE),
  (5, 2, 'Padre', TRUE),
  (3, 3, 'Madre', TRUE),
  (6, 3, 'Madre', TRUE);

INSERT INTO anios_lectivos (id, anio, fecha_inicio, fecha_fin, activo) VALUES
  (1, 2026, '2026-03-16', '2026-12-18', TRUE),
  (2, 2025, '2025-03-17', '2025-12-19', FALSE);

INSERT INTO grados (id, nombre, nivel) VALUES
  (1, 'Primer grado', 1),
  (2, 'Segundo grado', 2),
  (3, 'Tercer grado', 3),
  (4, 'Cuarto grado', 4),
  (5, 'Quinto grado', 5),
  (6, 'Sexto grado', 6);

INSERT INTO aulas (id, grado_id, anio_lectivo_id, seccion, capacidad) VALUES
  (1, 1, 1, 'A', 25),
  (2, 1, 1, 'B', 25),
  (3, 2, 1, 'A', 25),
  (4, 3, 1, 'A', 30);

INSERT INTO cursos (id, codigo, nombre) VALUES
  (1, 'MAT', 'MatemÃ¡tica'),
  (2, 'COM', 'ComunicaciÃ³n'),
  (3, 'PS',  'Personal Social'),
  (4, 'CYT', 'Ciencia y TecnologÃ­a'),
  (5, 'ART', 'Arte y Cultura'),
  (6, 'EF',  'EducaciÃ³n FÃ­sica');

INSERT INTO asignaciones_docentes (docente_id, curso_id, aula_id) VALUES
  (1, 1, 1), (1, 4, 1), (2, 2, 1), (2, 3, 1), (3, 5, 1), (3, 6, 1),
  (1, 1, 3), (1, 4, 3), (2, 2, 3), (2, 3, 3), (3, 5, 3), (3, 6, 3);

INSERT INTO matriculas (id, alumno_id, aula_id, fecha_matricula, estado) VALUES
  (1, 1, 1, '2026-03-02', 'ACTIVA'),
  (2, 2, 1, '2026-03-02', 'ACTIVA'),
  (3, 3, 1, '2026-03-03', 'ACTIVA'),
  (4, 4, 3, '2026-03-02', 'ACTIVA'),
  (5, 5, 3, '2026-03-03', 'ACTIVA'),
  (6, 6, 3, '2026-03-04', 'ACTIVA');

INSERT INTO calificaciones (matricula_id, curso_id, docente_id, periodo, nota, observacion) VALUES
  (1, 1, 1, 1, 17.50, 'Resuelve problemas con rapidez'),
  (1, 2, 2, 1, 16.00, NULL),
  (1, 4, 1, 1, 18.00, 'Muy buena participaciÃ³n'),
  (1, 1, 1, 2, 18.00, NULL),
  (2, 1, 1, 1, 15.00, NULL),
  (2, 2, 2, 1, 14.50, 'Debe reforzar la lectura'),
  (2, 4, 1, 1, 16.00, NULL),
  (3, 1, 1, 1, 13.50, 'Necesita apoyo en sumas con llevada'),
  (3, 2, 2, 1, 15.00, NULL),
  (4, 1, 1, 1, 19.00, 'Excelente desempeÃ±o'),
  (4, 2, 2, 1, 17.50, NULL),
  (4, 3, 2, 1, 18.00, NULL),
  (5, 1, 1, 1, 12.00, 'Se recomienda reuniÃ³n con el apoderado'),
  (5, 2, 2, 1, 13.00, NULL),
  (6, 1, 1, 1, 16.50, NULL),
  (6, 6, 3, 1, 19.00, 'Destaca en las actividades fÃ­sicas');

INSERT INTO asistencias (matricula_id, fecha, estado, observacion) VALUES
  (1, '2026-04-06', 'ASISTIO',     NULL),
  (2, '2026-04-06', 'TARDANZA',    'LlegÃ³ a las 8:20 a. m.'),
  (3, '2026-04-06', 'FALTA',       NULL),
  (1, '2026-04-07', 'ASISTIO',     NULL),
  (2, '2026-04-07', 'ASISTIO',     NULL),
  (3, '2026-04-07', 'JUSTIFICADA', 'Cita mÃ©dica presentada por la madre'),
  (4, '2026-04-06', 'ASISTIO',     NULL),
  (5, '2026-04-06', 'ASISTIO',     NULL),
  (6, '2026-04-06', 'TARDANZA',    NULL);

CREATE TABLE IF NOT EXISTS secuencias_codigos_escolares (
    prefijo VARCHAR(12) NOT NULL PRIMARY KEY,
    ultimo BIGINT NOT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS notas_evaluacion (
    matricula_id BIGINT NOT NULL,
    curso_id BIGINT NOT NULL,
    bimestre TINYINT NOT NULL,
    tipo VARCHAR(20) NOT NULL,
    semana TINYINT NOT NULL,
    nota DECIMAL(4,2) NULL,
    PRIMARY KEY (matricula_id, curso_id, bimestre, tipo, semana),
    CONSTRAINT fk_eval_matricula FOREIGN KEY (matricula_id) REFERENCES matriculas (id),
    CONSTRAINT fk_eval_curso FOREIGN KEY (curso_id) REFERENCES cursos (id),
    CONSTRAINT ck_eval_bimestre CHECK (bimestre BETWEEN 1 AND 4),
    CONSTRAINT ck_eval_semana CHECK (
        (tipo IN ('PRACTICA', 'PARTICIPACION') AND semana BETWEEN 1 AND 8)
        OR (tipo = 'MENSUAL' AND semana = 4)
        OR (tipo = 'BIMESTRAL' AND semana = 8)
    ),
    CONSTRAINT ck_eval_nota CHECK (nota BETWEEN 0 AND 20)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS calificaciones_calculadas (
    calificacion_id BIGINT NOT NULL PRIMARY KEY,
    nota_anterior DECIMAL(4,2) NULL,
    CONSTRAINT fk_nota_calculada FOREIGN KEY (calificacion_id)
        REFERENCES calificaciones (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS boletas_bimestrales (
    matricula_id BIGINT NOT NULL,
    bimestre TINYINT NOT NULL,
    pdf MEDIUMBLOB NOT NULL,
    PRIMARY KEY (matricula_id, bimestre),
    CONSTRAINT fk_boleta_matricula FOREIGN KEY (matricula_id) REFERENCES matriculas (id),
    CONSTRAINT ck_boleta_bimestre CHECK (bimestre BETWEEN 1 AND 4)
) ENGINE=InnoDB;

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
