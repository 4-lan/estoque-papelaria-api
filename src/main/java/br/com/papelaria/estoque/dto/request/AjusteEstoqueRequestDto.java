package br.com.papelaria.estoque.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record AjusteEstoqueRequestDto(

        @NotNull
        @PositiveOrZero
        Integer quantidadeContada,

        @Size(max = 255)
        String observacao
) {
}
