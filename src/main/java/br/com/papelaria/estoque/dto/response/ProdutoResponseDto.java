package br.com.papelaria.estoque.dto.response;

import java.math.BigDecimal;

public record ProdutoResponseDto(
        Long id,
        String nome,
        String descricao,
        String codigo,
        BigDecimal precoVenda,
        Integer quantidadeEstoque,
        Integer estoqueMinimo,
        Boolean ativo,
        Long categoriaId,
        String categoriaNome
) {
}
