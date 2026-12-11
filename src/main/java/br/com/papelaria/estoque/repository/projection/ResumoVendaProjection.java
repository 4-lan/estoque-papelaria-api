package br.com.papelaria.estoque.repository.projection;

import java.math.BigDecimal;

public interface ResumoVendaProjection {

    Long getTotalVendas();

    BigDecimal getFaturamentoBruto();

    BigDecimal getTotalDescontos();

    BigDecimal getFaturamentoLiquido();

    BigDecimal getTotalTroco();

}
