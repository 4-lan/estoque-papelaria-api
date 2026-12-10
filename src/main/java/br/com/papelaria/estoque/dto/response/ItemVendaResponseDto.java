package br.com.papelaria.estoque.dto.response;

import java.math.BigDecimal;

public record ItemVendaResponseDto(

        Long id,
        Long produtoId,
        String produtoNome,
        Integer quantidade,
        BigDecimal precoUnitario,
        BigDecimal subtotal
) {
}
