ALTER TABLE tb_vendas
    ADD COLUMN chave_idempotencia UUID,
    ADD COLUMN hash_requisicao VARCHAR(64);

ALTER TABLE tb_vendas
    ADD CONSTRAINT uk_venda_chave_idempotencia
        UNIQUE (chave_idempotencia);

ALTER TABLE tb_vendas
    ADD CONSTRAINT chk_venda_idempotencia
        CHECK (
            (
                chave_idempotencia IS NULL
                    AND hash_requisicao IS NULL
                )
                OR
            (
                chave_idempotencia IS NOT NULL
                    AND hash_requisicao IS NOT NULL
                    AND hash_requisicao ~ '^[0-9a-f]{64}$'
                )
            );