package br.com.papelaria.estoque.dto.request;

import br.com.papelaria.estoque.entity.enums.FormaPagamento;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record PagamentoVendaRequestDto(

        @NotNull
        FormaPagamento formaPagamento,

        @NotNull
        @Positive
        @Digits(integer = 10, fraction = 2)
        BigDecimal valor
) {
}
