-- Ejecutar una vez en una base creada antes de incorporar las justificaciones.
USE intranet_academica;

ALTER TABLE asistencias
    ADD COLUMN motivo_justificacion VARCHAR(500) NULL,
    ADD COLUMN estado_justificacion VARCHAR(15) NULL;
