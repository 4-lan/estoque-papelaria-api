package br.com.papelaria.estoque.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.util.List;

public record VendaRequestDto(

        @Valid
        @NotEmpty
        List<@NotNull ItemVendaRequestDto> itens,

        @NotEmpty
        @Valid
        List<@NotNull PagamentoVendaRequestDto> pagamentos,

        @PositiveOrZero
        @Digits(integer = 10, fraction = 2)
        BigDecimal desconto
) {
}
