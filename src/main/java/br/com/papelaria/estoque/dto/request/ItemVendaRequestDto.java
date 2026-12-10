package br.com.papelaria.estoque.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ItemVendaRequestDto(

        @NotNull
        @Positive
        Long produtoId,

        @NotNull
        @Positive
        Integer quantidade
) {
}
