ALTER TABLE tb_vendas
    ADD COLUMN data_hora_cancelamento TIMESTAMP,
    ADD COLUMN motivo_cancelamento VARCHAR(255),
    ADD COLUMN cancelado_por_id BIGINT;

ALTER TABLE tb_vendas
    ADD CONSTRAINT fk_venda_cancelado_por
        FOREIGN KEY (cancelado_por_id)
            REFERENCES tb_usuarios(id);

ALTER TABLE tb_vendas
    ADD CONSTRAINT chk_venda_cancelamento
        CHECK (
            (
                status = 'CONCLUIDA'
                    AND data_hora_cancelamento IS NULL
                    AND motivo_cancelamento IS NULL
                    AND cancelado_por_id IS NULL
                )
                OR
            (
                status = 'CANCELADA'
                    AND data_hora_cancelamento IS NOT NULL
                    AND motivo_cancelamento IS NOT NULL
                    AND TRIM(motivo_cancelamento) <> ''
                    AND cancelado_por_id IS NOT NULL
                )
            );