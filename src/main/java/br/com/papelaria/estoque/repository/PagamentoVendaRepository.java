package br.com.papelaria.estoque.repository;

import br.com.papelaria.estoque.entity.PagamentoVenda;
import br.com.papelaria.estoque.entity.enums.StatusVenda;
import br.com.papelaria.estoque.repository.projection.ResumoPagamentoVendaProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface PagamentoVendaRepository extends JpaRepository<PagamentoVenda, Long> {

    @Query("""
            SELECT
                p.formaPagamento AS formaPagamento,
                SUM(p.valor) AS valorTotal
            FROM PagamentoVenda p
            WHERE p.venda.status = :status
            AND p.venda.dataHora >= :inicio
            AND p.venda.dataHora < :fim
            GROUP BY p.formaPagamento
            ORDER BY p.formaPagamento
            """)
    List<ResumoPagamentoVendaProjection> buscarResumoPagamentosPorStatusEPeriodo(
            @Param("status") StatusVenda status,
            @Param("inicio") LocalDateTime inicio,
            @Param("fim") LocalDateTime fim
    );
}
