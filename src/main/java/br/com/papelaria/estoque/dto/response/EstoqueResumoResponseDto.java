package br.com.papelaria.estoque.dto.response;

import java.math.BigDecimal;

public record EstoqueResumoResponseDto(
        Long totalProdutos,
        Long totalProdutosAtivos,
        Long produtosEstoqueBaixo,
        BigDecimal valorTotalEstoque
) {
}
