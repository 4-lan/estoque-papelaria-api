package br.com.papelaria.estoque.dto.response;

import br.com.papelaria.estoque.entity.enums.StatusVenda;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record VendaResponseDto(
        Long id,
        Long usuarioId,
        String usuarioNome,
        LocalDateTime dataHora,
        BigDecimal valorSubtotal,
        BigDecimal desconto,
        BigDecimal valorTotal,
        BigDecimal valorRecebido,
        BigDecimal troco,
        StatusVenda status,
        LocalDateTime dataHoraCancelamento,
        String motivoCancelamento,
        Long canceladoPorId,
        List<ItemVendaResponseDto> itens,
        List<PagamentoVendaResponseDto> pagamentos
) {
}