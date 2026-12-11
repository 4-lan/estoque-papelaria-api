package br.com.papelaria.estoque.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ResumoVendasResponseDto(

        LocalDate dataInicial,
        LocalDate dataFinal,
        Long totalVendasConcluidas,
        Long totalVendasCanceladas,
        BigDecimal faturamentoBruto,
        BigDecimal totalDescontos,
        BigDecimal faturamentoLiquido,
        BigDecimal custoMercadoriasVendidas,
        BigDecimal lucroBruto,
        BigDecimal margemBruta,
        BigDecimal ticketMedio,
        Long totalProdutosVendidos,
        BigDecimal valorVendasCanceladas,
        List<ResumoFormaPagamentoResponseDto> formasPagamento
) {
}
