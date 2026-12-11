-- Adiciona as novas colunas
ALTER TABLE tb_vendas
    ADD COLUMN valor_recebido NUMERIC(12, 2),
    ADD COLUMN troco NUMERIC(12,2);

-- Atualiza as vendas existentes
UPDATE tb_vendas
SET valor_recebido = valor_total,
    troco          = 0.00;

-- Define as colunas como obrigatórias
ALTER TABLE tb_vendas
    ALTER COLUMN valor_recebido SET NOT NULL,
ALTER
COLUMN troco SET NOT NULL;

-- Adiciona restrições de integridade financeira
ALTER TABLE tb_vendas
    ADD CONSTRAINT chk_venda_valor_recebido
        CHECK (valor_recebido >= valor_total),

    ADD CONSTRAINT chk_venda_troco_positivo
        CHECK (troco >= 0),

    ADD CONSTRAINT chk_venda_calculo_troco
        CHECK (troco = valor_recebido - valor_total);