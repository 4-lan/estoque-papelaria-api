package br.com.papelaria.estoque.service;

import br.com.papelaria.estoque.dto.response.ResumoFormaPagamentoResponseDto;
import br.com.papelaria.estoque.dto.response.ResumoVendasResponseDto;
import br.com.papelaria.estoque.entity.enums.FormaPagamento;
import br.com.papelaria.estoque.entity.enums.StatusVenda;
import br.com.papelaria.estoque.repository.ItemVendaRepository;
import br.com.papelaria.estoque.repository.PagamentoVendaRepository;
import br.com.papelaria.estoque.repository.VendaRepository;
import br.com.papelaria.estoque.repository.projection.ResumoItemVendaProjection;
import br.com.papelaria.estoque.repository.projection.ResumoPagamentoVendaProjection;
import br.com.papelaria.estoque.repository.projection.ResumoVendaProjection;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ResumoVendaService {

    private final VendaRepository vendaRepository;
    private final ItemVendaRepository itemVendaRepository;
    private final PagamentoVendaRepository pagamentoVendaRepository;

    private void validarPeriodo(LocalDate dataInicial, LocalDate dataFinal) {

        if (dataInicial == null || dataFinal == null) {
            throw new IllegalArgumentException(
                    "As datas inicial e final são obrigatórias."
            );
        }

        if (dataInicial.isAfter(dataFinal)) {
            throw new IllegalArgumentException(
                    "A data inicial não pode ser posterior à data final."
            );
        }
    }

    private BigDecimal calcularLucroBruto(
            BigDecimal faturamentoLiquido,
            BigDecimal custoMercadoriasVendidas
    ) {
        return faturamentoLiquido.subtract(custoMercadoriasVendidas);
    }

    private BigDecimal calcularMargemBruta(
            BigDecimal lucroBruto,
            BigDecimal faturamentoLiquido
    ) {

        if (faturamentoLiquido.signum() == 0) {
            return BigDecimal.ZERO.setScale(2);
        }

        return lucroBruto
                .multiply(BigDecimal.valueOf(100))
                .divide(faturamentoLiquido, 2, RoundingMode.HALF_UP);
    }

    private BigDecimal calcularTicketMedio(
            BigDecimal faturamentoLiquido,
            Long totalVendasConcluidas
    ) {

        if (totalVendasConcluidas == 0) {
            return BigDecimal.ZERO.setScale(2);
        }

        return faturamentoLiquido.divide(
                BigDecimal.valueOf(totalVendasConcluidas),
                2,
                RoundingMode.HALF_UP
        );
    }

    private List<ResumoFormaPagamentoResponseDto> consolidarFormasPagamento(
            List<ResumoPagamentoVendaProjection> pagamentos,
            BigDecimal totalTroco
    ) {

        return pagamentos.stream()
                .map(pagamento -> {

                    BigDecimal valorTotal = pagamento.getValorTotal();

                    if (pagamento.getFormaPagamento() == FormaPagamento.DINHEIRO) {
                        valorTotal = valorTotal.subtract(totalTroco);
                    }

                    return new ResumoFormaPagamentoResponseDto(
                            pagamento.getFormaPagamento(),
                            valorTotal
                    );
                })
                .toList();
    }

    @Transactional(
            readOnly = true,
            isolation = Isolation.REPEATABLE_READ
    )
    public ResumoVendasResponseDto buscarResumoFinanceiro(
            LocalDate dataInicial,
            LocalDate dataFinal
    ) {

        validarPeriodo(dataInicial, dataFinal);

        LocalDateTime inicio = dataInicial.atStartOfDay();
        LocalDateTime fim = dataFinal.plusDays(1).atStartOfDay();

        ResumoVendaProjection concluidas =
                vendaRepository.buscarResumoPorStatusEPeriodo(
                        StatusVenda.CONCLUIDA, inicio, fim
                );

        ResumoVendaProjection canceladas =
                vendaRepository.buscarResumoPorStatusEPeriodo(
                        StatusVenda.CANCELADA, inicio, fim
                );

        ResumoItemVendaProjection itens =
                itemVendaRepository.buscarResumoItensPorStatusEPeriodo(
                        StatusVenda.CONCLUIDA, inicio, fim
                );

        List<ResumoPagamentoVendaProjection> pagamentos =
                pagamentoVendaRepository.buscarResumoPagamentosPorStatusEPeriodo(
                        StatusVenda.CONCLUIDA, inicio, fim
                );

        BigDecimal faturamentoLiquido =
                concluidas.getFaturamentoLiquido();

        BigDecimal custoMercadoriasVendidas =
                itens.getCustoMercadoriasVendidas();

        BigDecimal lucroBruto = calcularLucroBruto(
                faturamentoLiquido,
                custoMercadoriasVendidas
        );

        BigDecimal margemBruta = calcularMargemBruta(
                lucroBruto,
                faturamentoLiquido
        );

        BigDecimal ticketMedio = calcularTicketMedio(
                faturamentoLiquido,
                concluidas.getTotalVendas()
        );

        List<ResumoFormaPagamentoResponseDto> formasPagamento =
                consolidarFormasPagamento(
                        pagamentos,
                        concluidas.getTotalTroco()
                );

        return new ResumoVendasResponseDto(
                dataInicial,
                dataFinal,
                concluidas.getTotalVendas(),
                canceladas.getTotalVendas(),
                concluidas.getFaturamentoBruto(),
                concluidas.getTotalDescontos(),
                faturamentoLiquido,
                custoMercadoriasVendidas,
                lucroBruto,
                margemBruta,
                ticketMedio,
                itens.getTotalProdutosVendidos(),
                canceladas.getFaturamentoLiquido(),
                formasPagamento
        );
    }
}
