package br.com.papelaria.estoque.dto.response;

import java.math.BigDecimal;

public record ProdutoAdminResponseDto(

        Long id,
        String nome,
        String descricao,
        String codigo,
        BigDecimal precoCusto,
        BigDecimal precoVenda,
        Integer quantidadeEstoque,
        Integer estoqueMinimo,
        Boolean ativo,
        Long categoriaId,
        String categoriaNome
) {
}
