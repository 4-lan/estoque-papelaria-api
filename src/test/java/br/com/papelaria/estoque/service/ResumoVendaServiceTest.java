package br.com.papelaria.estoque.service;

import br.com.papelaria.estoque.entity.enums.StatusVenda;
import br.com.papelaria.estoque.repository.ItemVendaRepository;
import br.com.papelaria.estoque.repository.PagamentoVendaRepository;
import br.com.papelaria.estoque.repository.VendaRepository;
import br.com.papelaria.estoque.repository.projection.ResumoVendaProjection;
import br.com.papelaria.estoque.dto.response.ResumoVendasResponseDto;
import br.com.papelaria.estoque.entity.enums.FormaPagamento;
import br.com.papelaria.estoque.repository.projection.ResumoItemVendaProjection;
import br.com.papelaria.estoque.repository.projection.ResumoPagamentoVendaProjection;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.verify;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verifyNoInteractions;


import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResumoVendaServiceTest {

    @Mock
    private VendaRepository vendaRepository;

    @Mock
    private ItemVendaRepository itemVendaRepository;

    @Mock
    private PagamentoVendaRepository pagamentoVendaRepository;

    @InjectMocks
    private ResumoVendaService resumoVendaService;

    @Test
    void deveLancarExcecaoQuandoDataInicialForNula() {

        // Arrange
        LocalDate dataFinal = LocalDate.of(2026, 12, 11);

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> resumoVendaService.buscarResumoFinanceiro(
                        null, dataFinal
                )
        );

        assertEquals("As datas inicial e final são obrigatórias.", exception.getMessage());

        verifyNoInteractions(
                vendaRepository,
                itemVendaRepository,
                pagamentoVendaRepository
        );
    }

    @Test
    void deveLancarExcecaoQuandoDataFinalForNula() {

        // Arrange
        LocalDate dataInicial = LocalDate.of(2026, 12, 11);

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> resumoVendaService.buscarResumoFinanceiro(
                        dataInicial, null
                )
        );

        assertEquals("As datas inicial e final são obrigatórias.", exception.getMessage());

        verifyNoInteractions(
                vendaRepository,
                itemVendaRepository,
                pagamentoVendaRepository
        );
    }

    @Test
    void deveLancarExcecaoQuandoPeriodoForInvertido() {

        // Arrange
        LocalDate dataInicial = LocalDate.of(2026, 12, 12);
        LocalDate dataFinal = LocalDate.of(2026, 12, 11);

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> resumoVendaService.buscarResumoFinanceiro(
                        dataInicial, dataFinal
                )
        );

        assertEquals("A data inicial não pode ser posterior à data final.", exception.getMessage());

        verifyNoInteractions(
                vendaRepository,
                itemVendaRepository,
                pagamentoVendaRepository
        );
    }

    @Test
    void deveGerarResumoFinanceiroCorretamente() {

        // Arrange
        LocalDate dataInicial = LocalDate.of(2026, 12, 1);
        LocalDate dataFinal = LocalDate.of(2026, 12, 31);

        LocalDateTime inicio = dataInicial.atStartOfDay();
        LocalDateTime fim = dataFinal.plusDays(1).atStartOfDay();

        ResumoVendaProjection concluidas =
                criarResumoConcluidas(4L, "225.00", "3.00", "222.00", "5.00");

        ResumoVendaProjection canceladas =
                criarResumoCanceladas(5L, "172.00");

        ResumoItemVendaProjection itens =
                criarResumoItens("116.00", 21L);

        ResumoPagamentoVendaProjection dinheiro =
                criarPagamento(FormaPagamento.DINHEIRO, "20.00");

        ResumoPagamentoVendaProjection pix =
                criarPagamento(FormaPagamento.PIX, "207.00");

        configurarConsultas(inicio, fim, concluidas, canceladas, itens, List.of(dinheiro, pix));

        // Act
        ResumoVendasResponseDto resultado =
                resumoVendaService.buscarResumoFinanceiro(
                        dataInicial, dataFinal
                );

        // Assert
        assertEquals(dataInicial, resultado.dataInicial());
        assertEquals(dataFinal, resultado.dataFinal());

        assertEquals(4L, resultado.totalVendasConcluidas());
        assertEquals(5L, resultado.totalVendasCanceladas());

        assertEquals(new BigDecimal("225.00"), resultado.faturamentoBruto());

        assertEquals(new BigDecimal("3.00"), resultado.totalDescontos());

        assertEquals(new BigDecimal("222.00"), resultado.faturamentoLiquido());

        assertEquals(new BigDecimal("116.00"), resultado.custoMercadoriasVendidas());

        assertEquals(new BigDecimal("106.00"), resultado.lucroBruto());

        assertEquals(new BigDecimal("47.75"), resultado.margemBruta());

        assertEquals(new BigDecimal("55.50"), resultado.ticketMedio());

        assertEquals(21L, resultado.totalProdutosVendidos());

        assertEquals(new BigDecimal("172.00"), resultado.valorVendasCanceladas());

        assertEquals(2, resultado.formasPagamento().size());

        assertEquals(FormaPagamento.DINHEIRO, resultado.formasPagamento().get(0).formaPagamento());

        assertEquals(new BigDecimal("15.00"), resultado.formasPagamento().get(0).valorTotal());

        assertEquals(FormaPagamento.PIX, resultado.formasPagamento().get(1).formaPagamento());

        assertEquals(new BigDecimal("207.00"), resultado.formasPagamento().get(1).valorTotal());

        BigDecimal totalPagamentos = resultado.formasPagamento()
                .stream()
                .map(pagamento -> pagamento.valorTotal())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        assertEquals(resultado.faturamentoLiquido(), totalPagamentos);

        verificarConsultas(inicio, fim);
    }

    @Test
    void deveRetornarResumoZeradoQuandoNaoHouverVendas() {

        // Arrange
        LocalDate dataInicial = LocalDate.of(2026, 12, 1);
        LocalDate dataFinal = LocalDate.of(2026, 12, 10);

        LocalDateTime inicio = dataInicial.atStartOfDay();
        LocalDateTime fim = dataFinal.plusDays(1).atStartOfDay();

        ResumoVendaProjection concluidas =
                criarResumoConcluidas(0L, "0", "0", "0", "0");

        ResumoVendaProjection canceladas =
                criarResumoCanceladas(0L, "0");

        ResumoItemVendaProjection itens =
                criarResumoItens("0", 0L);

        configurarConsultas(inicio, fim, concluidas, canceladas, itens, List.of());

        // Act
        ResumoVendasResponseDto resultado =
                resumoVendaService.buscarResumoFinanceiro(
                        dataInicial, dataFinal
                );

        // Assert
        assertEquals(dataInicial, resultado.dataInicial());
        assertEquals(dataFinal, resultado.dataFinal());

        assertEquals(0L, resultado.totalVendasConcluidas());
        assertEquals(0L, resultado.totalVendasCanceladas());
        assertEquals(0L, resultado.totalProdutosVendidos());

        assertEquals(0, resultado.faturamentoBruto().signum());
        assertEquals(0, resultado.totalDescontos().signum());
        assertEquals(0, resultado.faturamentoLiquido().signum());
        assertEquals(0, resultado.custoMercadoriasVendidas().signum());
        assertEquals(0, resultado.lucroBruto().signum());
        assertEquals(0, resultado.valorVendasCanceladas().signum());

        assertEquals(new BigDecimal("0.00"), resultado.margemBruta());

        assertEquals(new BigDecimal("0.00"), resultado.ticketMedio());

        assertEquals(0, resultado.formasPagamento().size());

        verificarConsultas(inicio, fim);
    }

    @Test
    void devePermitirDataInicialEFinalIguais() {

        // Arrange
        LocalDate dataInicial = LocalDate.of(2026, 12, 11);
        LocalDate dataFinal = LocalDate.of(2026, 12, 11);

        LocalDateTime inicio = LocalDateTime.of(
                2026, 12, 11, 0, 0
        );

        LocalDateTime fim = LocalDateTime.of(
                2026, 12, 12, 0, 0
        );

        ResumoVendaProjection concluidas =
                criarResumoConcluidas(1L, "100.00", "0", "100.00", "0");

        ResumoVendaProjection canceladas =
                criarResumoCanceladas(0L, "0");

        ResumoItemVendaProjection itens =
                criarResumoItens("60.00", 5L);

        ResumoPagamentoVendaProjection pix =
                criarPagamento(FormaPagamento.PIX, "100.00");

        configurarConsultas(inicio, fim, concluidas, canceladas, itens, List.of(pix));

        // Act
        ResumoVendasResponseDto resultado =
                resumoVendaService.buscarResumoFinanceiro(
                        dataInicial, dataFinal
                );

        // Assert
        assertEquals(dataInicial, resultado.dataInicial());
        assertEquals(dataFinal, resultado.dataFinal());

        assertEquals(1L, resultado.totalVendasConcluidas());
        assertEquals(0L, resultado.totalVendasCanceladas());
        assertEquals(5L, resultado.totalProdutosVendidos());

        assertEquals(new BigDecimal("100.00"), resultado.faturamentoBruto());

        assertEquals(0, resultado.totalDescontos().signum());

        assertEquals(new BigDecimal("100.00"), resultado.faturamentoLiquido());

        assertEquals(new BigDecimal("60.00"), resultado.custoMercadoriasVendidas());

        assertEquals(new BigDecimal("40.00"), resultado.lucroBruto());

        assertEquals(new BigDecimal("40.00"), resultado.margemBruta());

        assertEquals(new BigDecimal("100.00"), resultado.ticketMedio());

        assertEquals(0, resultado.valorVendasCanceladas().signum());

        assertEquals(1, resultado.formasPagamento().size());

        assertEquals(FormaPagamento.PIX, resultado.formasPagamento().get(0).formaPagamento());

        assertEquals(new BigDecimal("100.00"), resultado.formasPagamento().get(0).valorTotal());

        // Verify
        verificarConsultas(inicio, fim);
    }

    @Test
    void deveCalcularLucroBrutoNegativoCorretamente() {

        // Arrange
        LocalDate dataInicial = LocalDate.of(2026, 12, 1);
        LocalDate dataFinal = LocalDate.of(2026, 12, 31);

        LocalDateTime inicio = dataInicial.atStartOfDay();
        LocalDateTime fim = dataFinal.plusDays(1).atStartOfDay();

        ResumoVendaProjection concluidas =
                criarResumoConcluidas(1L, "100.00", "20.00", "80.00", "0");

        ResumoVendaProjection canceladas =
                criarResumoCanceladas(0L, "0");

        ResumoItemVendaProjection itens =
                criarResumoItens("100.00", 5L);

        ResumoPagamentoVendaProjection pix =
                criarPagamento(FormaPagamento.PIX, "80.00");

        configurarConsultas(inicio, fim, concluidas, canceladas, itens, List.of(pix));

        // Act
        ResumoVendasResponseDto resultado =
                resumoVendaService.buscarResumoFinanceiro(
                        dataInicial, dataFinal
                );

        // Assert
        assertEquals(new BigDecimal("80.00"), resultado.faturamentoLiquido());

        assertEquals(new BigDecimal("100.00"), resultado.custoMercadoriasVendidas());

        assertEquals(new BigDecimal("-20.00"), resultado.lucroBruto());

        assertEquals(new BigDecimal("-25.00"), resultado.margemBruta());

        assertEquals(new BigDecimal("80.00"), resultado.ticketMedio());

        // Verify
        verificarConsultas(inicio, fim);
    }

    @Test
    void deveArredondarMargemBrutaCorretamente() {

        // Arrange
        LocalDate dataInicial = LocalDate.of(2026, 12, 11);
        LocalDate dataFinal = LocalDate.of(2026, 12, 11);

        LocalDateTime inicio = dataInicial.atStartOfDay();
        LocalDateTime fim = dataFinal.plusDays(1).atStartOfDay();

        ResumoVendaProjection concluidas =
                criarResumoConcluidas(1L, "150.00", "0", "150.00", "0");

        ResumoVendaProjection canceladas =
                criarResumoCanceladas(0L, "0");

        ResumoItemVendaProjection itens =
                criarResumoItens("100.00", 10L);

        ResumoPagamentoVendaProjection pix =
                criarPagamento(FormaPagamento.PIX, "150.00");

        configurarConsultas(inicio, fim, concluidas, canceladas, itens, List.of(pix));

        // Act
        ResumoVendasResponseDto resultado =
                resumoVendaService.buscarResumoFinanceiro(
                        dataInicial, dataFinal
                );

        // Assert
        assertEquals(new BigDecimal("50.00"), resultado.lucroBruto());

        assertEquals(new BigDecimal("33.33"), resultado.margemBruta());

        assertEquals(2, resultado.margemBruta().scale());
    }

    @Test
    void deveArredondarTicketMedioCorretamente() {

        // Arrange
        LocalDate dataInicial = LocalDate.of(2026, 12, 11);
        LocalDate dataFinal = LocalDate.of(2026, 12, 11);

        LocalDateTime inicio = dataInicial.atStartOfDay();
        LocalDateTime fim = dataFinal.plusDays(1).atStartOfDay();

        ResumoVendaProjection concluidas =
                criarResumoConcluidas(3L, "100.00", "0", "100.00", "0");

        ResumoVendaProjection canceladas =
                criarResumoCanceladas(0L, "0");

        ResumoItemVendaProjection itens =
                criarResumoItens("60.00", 10L);

        ResumoPagamentoVendaProjection pix =
                criarPagamento(FormaPagamento.PIX, "100.00");

        configurarConsultas(inicio, fim, concluidas, canceladas, itens, List.of(pix));

        // Act
        ResumoVendasResponseDto resultado =
                resumoVendaService.buscarResumoFinanceiro(
                        dataInicial, dataFinal
                );

        // Assert
        assertEquals(new BigDecimal("33.33"), resultado.ticketMedio());

        assertEquals(2, resultado.ticketMedio().scale());
    }

    @Test
    void deveGerarResumoQuandoHouverApenasVendasCanceladas() {

        // Arrange
        LocalDate dataInicial = LocalDate.of(2026, 12, 11);
        LocalDate dataFinal = LocalDate.of(2026, 12, 11);

        LocalDateTime inicio = dataInicial.atStartOfDay();
        LocalDateTime fim = dataFinal.plusDays(1).atStartOfDay();

        ResumoVendaProjection concluidas =
                criarResumoConcluidas(0L, "0", "0", "0", "0");

        ResumoVendaProjection canceladas =
                criarResumoCanceladas(3L, "150.00");

        ResumoItemVendaProjection itens =
                criarResumoItens("0", 0L);

        configurarConsultas(inicio, fim, concluidas, canceladas, itens, List.of());

        // Act
        ResumoVendasResponseDto resultado =
                resumoVendaService.buscarResumoFinanceiro(
                        dataInicial, dataFinal
                );

        // Assert
        assertEquals(0L, resultado.totalVendasConcluidas());
        assertEquals(3L, resultado.totalVendasCanceladas());

        assertEquals(new BigDecimal("150.00"), resultado.valorVendasCanceladas());

        assertEquals(BigDecimal.ZERO, resultado.faturamentoBruto());

        assertEquals(BigDecimal.ZERO, resultado.totalDescontos());

        assertEquals(BigDecimal.ZERO, resultado.faturamentoLiquido());

        assertEquals(BigDecimal.ZERO, resultado.custoMercadoriasVendidas());

        assertEquals(BigDecimal.ZERO, resultado.lucroBruto());

        assertEquals(new BigDecimal("0.00"), resultado.margemBruta());

        assertEquals(new BigDecimal("0.00"), resultado.ticketMedio());

        assertEquals(0L, resultado.totalProdutosVendidos());

        assertEquals(0, resultado.formasPagamento().size());
    }

    @Test
    void deveDescontarTrocoDosPagamentosEmDinheiro() {

        // Arrange
        LocalDate dataInicial = LocalDate.of(2026, 12, 11);
        LocalDate dataFinal = LocalDate.of(2026, 12, 11);

        LocalDateTime inicio = dataInicial.atStartOfDay();
        LocalDateTime fim = dataFinal.plusDays(1).atStartOfDay();

        ResumoVendaProjection concluidas =
                criarResumoConcluidas(2L, "110.00", "10.00", "100.00", "30.00");

        ResumoVendaProjection canceladas =
                criarResumoCanceladas(0L, "0");

        ResumoItemVendaProjection itens =
                criarResumoItens("60.00", 10L);

        ResumoPagamentoVendaProjection dinheiro =
                criarPagamento(FormaPagamento.DINHEIRO, "130.00");

        configurarConsultas(inicio, fim, concluidas, canceladas, itens, List.of(dinheiro));

        // Act
        ResumoVendasResponseDto resultado =
                resumoVendaService.buscarResumoFinanceiro(
                        dataInicial, dataFinal
                );

        // Assert
        assertEquals(1, resultado.formasPagamento().size());

        assertEquals(FormaPagamento.DINHEIRO, resultado.formasPagamento().get(0).formaPagamento());

        assertEquals(new BigDecimal("100.00"), resultado.formasPagamento().get(0).valorTotal());

        assertEquals(resultado.faturamentoLiquido(), resultado.formasPagamento().get(0).valorTotal());

        assertEquals(new BigDecimal("50.00"), resultado.ticketMedio());
    }

    @Test
    void devePreservarPagamentosQuandoNaoHouverTroco() {

        // Arrange
        LocalDate dataInicial = LocalDate.of(2026, 12, 11);
        LocalDate dataFinal = LocalDate.of(2026, 12, 11);

        LocalDateTime inicio = dataInicial.atStartOfDay();
        LocalDateTime fim = dataFinal.plusDays(1).atStartOfDay();

        ResumoVendaProjection concluidas =
                criarResumoConcluidas(2L, "200.00", "0", "200.00", "0");

        ResumoVendaProjection canceladas =
                criarResumoCanceladas(0L, "0");

        ResumoItemVendaProjection itens =
                criarResumoItens("120.00", 10L);

        ResumoPagamentoVendaProjection pix =
                criarPagamento(FormaPagamento.PIX, "200.00");

        configurarConsultas(inicio, fim, concluidas, canceladas, itens, List.of(pix));

        // Act
        ResumoVendasResponseDto resultado =
                resumoVendaService.buscarResumoFinanceiro(
                        dataInicial, dataFinal
                );

        // Assert
        assertEquals(1, resultado.formasPagamento().size());

        assertEquals(FormaPagamento.PIX, resultado.formasPagamento().get(0).formaPagamento());

        assertEquals(new BigDecimal("200.00"), resultado.formasPagamento().get(0).valorTotal());

        assertEquals(resultado.faturamentoLiquido(), resultado.formasPagamento().get(0).valorTotal());

        assertEquals(new BigDecimal("80.00"), resultado.lucroBruto());

        assertEquals(new BigDecimal("40.00"), resultado.margemBruta());

        assertEquals(new BigDecimal("100.00"), resultado.ticketMedio());
    }

    private ResumoVendaProjection criarResumoConcluidas(
            long quantidade, String bruto, String descontos,
            String liquido, String troco) {
        ResumoVendaProjection resumo = mock(ResumoVendaProjection.class);
        when(resumo.getTotalVendas()).thenReturn(quantidade);
        when(resumo.getFaturamentoBruto()).thenReturn(new BigDecimal(bruto));
        when(resumo.getTotalDescontos()).thenReturn(new BigDecimal(descontos));
        when(resumo.getFaturamentoLiquido()).thenReturn(new BigDecimal(liquido));
        when(resumo.getTotalTroco()).thenReturn(new BigDecimal(troco));
        return resumo;
    }

    private ResumoVendaProjection criarResumoCanceladas(long quantidade, String valor) {
        ResumoVendaProjection resumo = mock(ResumoVendaProjection.class);
        when(resumo.getTotalVendas()).thenReturn(quantidade);
        when(resumo.getFaturamentoLiquido()).thenReturn(new BigDecimal(valor));
        return resumo;
    }

    private ResumoItemVendaProjection criarResumoItens(String custo, long quantidade) {
        ResumoItemVendaProjection resumo = mock(ResumoItemVendaProjection.class);
        when(resumo.getCustoMercadoriasVendidas()).thenReturn(new BigDecimal(custo));
        when(resumo.getTotalProdutosVendidos()).thenReturn(quantidade);
        return resumo;
    }

    private ResumoPagamentoVendaProjection criarPagamento(FormaPagamento forma, String valor) {
        ResumoPagamentoVendaProjection pagamento = mock(ResumoPagamentoVendaProjection.class);
        when(pagamento.getFormaPagamento()).thenReturn(forma);
        when(pagamento.getValorTotal()).thenReturn(new BigDecimal(valor));
        return pagamento;
    }

    private void configurarConsultas(
            LocalDateTime inicio, LocalDateTime fim,
            ResumoVendaProjection concluidas, ResumoVendaProjection canceladas,
            ResumoItemVendaProjection itens, List<ResumoPagamentoVendaProjection> pagamentos) {
        when(vendaRepository.buscarResumoPorStatusEPeriodo(
                StatusVenda.CONCLUIDA, inicio, fim)).thenReturn(concluidas);
        when(vendaRepository.buscarResumoPorStatusEPeriodo(
                StatusVenda.CANCELADA, inicio, fim)).thenReturn(canceladas);
        when(itemVendaRepository.buscarResumoItensPorStatusEPeriodo(
                StatusVenda.CONCLUIDA, inicio, fim)).thenReturn(itens);
        when(pagamentoVendaRepository.buscarResumoPagamentosPorStatusEPeriodo(
                StatusVenda.CONCLUIDA, inicio, fim)).thenReturn(pagamentos);
    }

    private void verificarConsultas(LocalDateTime inicio, LocalDateTime fim) {
        verify(vendaRepository).buscarResumoPorStatusEPeriodo(
                StatusVenda.CONCLUIDA, inicio, fim
        );

        verify(vendaRepository).buscarResumoPorStatusEPeriodo(
                StatusVenda.CANCELADA, inicio, fim
        );

        verify(itemVendaRepository).buscarResumoItensPorStatusEPeriodo(
                StatusVenda.CONCLUIDA, inicio, fim
        );

        verify(pagamentoVendaRepository)
                .buscarResumoPagamentosPorStatusEPeriodo(
                        StatusVenda.CONCLUIDA, inicio, fim
                );
    }
}
