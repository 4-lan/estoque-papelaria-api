package br.com.papelaria.estoque.dto.response;

import br.com.papelaria.estoque.entity.enums.TipoMovimentacao;

import java.time.LocalDateTime;

public record MovimentacaoResponseDto(
        Long id,
        Long produtoId,
        String produtoNome,
        TipoMovimentacao tipoMovimentacao,
        Integer quantidade,
        LocalDateTime dataHora,
        String observacao
) {
}
