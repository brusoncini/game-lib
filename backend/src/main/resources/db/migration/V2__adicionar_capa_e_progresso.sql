ALTER TABLE jogo ADD COLUMN capa_url VARCHAR(2048);
ALTER TABLE jogo ADD COLUMN horas_jogadas NUMERIC(9, 2) DEFAULT 0 NOT NULL;
ALTER TABLE jogo ADD COLUMN data_inicio DATE;
ALTER TABLE jogo ADD COLUMN data_conclusao DATE;

ALTER TABLE jogo ADD CONSTRAINT jogo_horas_validas CHECK (horas_jogadas >= 0);
ALTER TABLE jogo ADD CONSTRAINT jogo_datas_validas CHECK (data_conclusao >= data_inicio);
