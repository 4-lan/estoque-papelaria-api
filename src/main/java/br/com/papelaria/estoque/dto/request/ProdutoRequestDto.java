package br.com.papelaria.estoque.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record ProdutoRequestDto(

        @NotBlank
        @Size(max = 150)
        String nome,

        @Size(max = 255)
        String descricao,

        @Size(max = 50)
        String codigo,

        @NotNull
        @PositiveOrZero
        BigDecimal precoCusto,

        @NotNull
        @Positive
        BigDecimal precoVenda,

        @NotNull
        @PositiveOrZero
        Integer estoqueMinimo,

        @NotNull
        Long categoriaId
) {
}
