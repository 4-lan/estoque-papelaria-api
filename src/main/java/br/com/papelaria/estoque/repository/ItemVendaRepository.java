package br.com.papelaria.estoque.repository;

import br.com.papelaria.estoque.entity.ItemVenda;
import br.com.papelaria.estoque.entity.enums.StatusVenda;
import br.com.papelaria.estoque.repository.projection.ResumoItemVendaProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface ItemVendaRepository extends JpaRepository<ItemVenda, Long> {

    @Query("""
            SELECT
                COALESCE(SUM(i.precoCustoUnitario * i.quantidade), 0)
                    AS custoMercadoriasVendidas,
                COALESCE(SUM(i.quantidade), 0)
                    AS totalProdutosVendidos
            FROM ItemVenda i
            WHERE i.venda.status = :status
            AND i.venda.dataHora >= :inicio
            AND i.venda.dataHora < :fim
            """)
    ResumoItemVendaProjection buscarResumoItensPorStatusEPeriodo(
            @Param("status") StatusVenda status,
            @Param("inicio") LocalDateTime inicio,
            @Param("fim") LocalDateTime fim
    );
}
