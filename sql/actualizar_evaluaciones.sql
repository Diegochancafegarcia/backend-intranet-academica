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
