-- Las marcas anteriores conservan su carácter diario (bloque 0).
USE intranet_academica;

ALTER TABLE asistencias
    ADD COLUMN bloque_horario_id BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN curso_clase VARCHAR(100) NULL,
    ADD COLUMN inicio_clase TIME NULL,
    ADD COLUMN fin_clase TIME NULL,
    DROP INDEX uk_asistencia,
    ADD UNIQUE KEY uk_asistencia (matricula_id, fecha, bloque_horario_id);
