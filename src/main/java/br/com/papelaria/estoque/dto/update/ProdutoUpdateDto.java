package br.com.papelaria.estoque.dto.update;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ProdutoUpdateDto(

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