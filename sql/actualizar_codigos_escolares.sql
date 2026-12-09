CREATE TABLE IF NOT EXISTS secuencias_codigos_escolares (
    prefijo VARCHAR(12) NOT NULL PRIMARY KEY,
    ultimo BIGINT NOT NULL
) ENGINE=InnoDB;
