CREATE TABLE IF NOT EXISTS boletas_bimestrales (
    matricula_id BIGINT NOT NULL,
    bimestre TINYINT NOT NULL,
    pdf MEDIUMBLOB NOT NULL,
    PRIMARY KEY (matricula_id, bimestre),
    CONSTRAINT fk_boleta_matricula FOREIGN KEY (matricula_id) REFERENCES matriculas (id),
    CONSTRAINT ck_boleta_bimestre CHECK (bimestre BETWEEN 1 AND 4)
) ENGINE=InnoDB;
