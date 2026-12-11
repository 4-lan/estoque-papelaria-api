package br.com.papelaria.estoque.repository.projection;

import java.math.BigDecimal;

public interface ResumoItemVendaProjection {

    BigDecimal getCustoMercadoriasVendidas();

    Long getTotalProdutosVendidos();
}
