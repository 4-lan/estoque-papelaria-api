package br.com.papelaria.estoque.repository.projection;

import br.com.papelaria.estoque.entity.enums.FormaPagamento;

import java.math.BigDecimal;

public interface ResumoPagamentoVendaProjection {

    FormaPagamento getFormaPagamento();

    BigDecimal getValorTotal();
}
