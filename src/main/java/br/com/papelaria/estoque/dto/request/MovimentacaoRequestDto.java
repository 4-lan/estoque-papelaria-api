package br.com.papelaria.estoque.dto.request;

import br.com.papelaria.estoque.entity.enums.TipoMovimentacao;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record MovimentacaoRequestDto(

        @NotNull
        Long produtoId,

        @NotNull
        TipoMovimentacao tipoMovimentacao,

        @NotNull
        @Positive
        Integer quantidade,

        @Size(max = 255)
        String observacao
) {
}
