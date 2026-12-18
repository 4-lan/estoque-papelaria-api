package br.com.papelaria.estoque.repository;

import br.com.papelaria.estoque.entity.Venda;
import br.com.papelaria.estoque.entity.enums.StatusVenda;
import br.com.papelaria.estoque.repository.projection.ResumoVendaProjection;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VendaRepository extends JpaRepository<Venda, Long>,
        JpaSpecificationExecutor<Venda> {

    Optional<Venda> findByChaveIdempotencia(
            UUID chaveIdempotencia
    );

    List<Venda> findByUsuarioId(Long usuarioId);

    List<Venda> findByStatus(StatusVenda status);

    List<Venda> findByDataHoraBetween(
            LocalDateTime inicio,
            LocalDateTime fim
    );

    Page<Venda> findByDataHoraGreaterThanEqualAndDataHoraLessThan(
            LocalDateTime inicio,
            LocalDateTime fim,
            Pageable pageable
    );

    Page<Venda> findByUsuarioId(
            Long usuarioId,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM Venda v WHERE v.id = :id")
    Optional<Venda> findByIdForUpdate(
            @Param("id") Long id
    );

    @Query("""
        SELECT
            COUNT(v.id) AS totalVendas,
            COALESCE(SUM(v.valorSubtotal), 0) AS faturamentoBruto,
            COALESCE(SUM(v.desconto), 0) AS totalDescontos,
            COALESCE(SUM(v.valorTotal), 0) AS faturamentoLiquido,
            COALESCE(SUM(v.troco), 0) AS totalTroco
        FROM Venda v
        WHERE v.status = :status
        AND v.dataHora >= :inicio
        AND v.dataHora < :fim
        """)
    ResumoVendaProjection buscarResumoPorStatusEPeriodo(
            @Param("status") StatusVenda status,
            @Param("inicio") LocalDateTime inicio,
            @Param("fim") LocalDateTime fim
    );
}