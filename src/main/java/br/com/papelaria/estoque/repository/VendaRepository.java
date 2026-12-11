package br.com.papelaria.estoque.repository;

import br.com.papelaria.estoque.entity.Venda;
import br.com.papelaria.estoque.entity.enums.StatusVenda;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface VendaRepository extends JpaRepository<Venda, Long> {

    List<Venda> findByUsuarioId(Long usuarioId);

    List<Venda> findByStatus(StatusVenda status);

    List<Venda> findByDataHoraBetween(LocalDateTime inicio, LocalDateTime fim);

    Page<Venda> findByDataHoraGreaterThanEqualAndDataHoraLessThan(
            LocalDateTime inicio,
            LocalDateTime fim,
            Pageable pageable
    );

    Page<Venda> findByUsuarioId(Long usuarioId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM Venda v WHERE v.id = :id")
    Optional<Venda> findByIdForUpdate(@Param("id") Long id);
}
