package br.com.papelaria.estoque.dto.response;

import br.com.papelaria.estoque.entity.enums.FormaPagamento;

import java.math.BigDecimal;

public record PagamentoVendaResponseDto(

        Long id,
        FormaPagamento formaPagamento,
        BigDecimal valor
) {
}
