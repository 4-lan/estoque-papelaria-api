package br.com.papelaria.estoque.repository;

import br.com.papelaria.estoque.entity.Venda;
import br.com.papelaria.estoque.entity.enums.StatusVenda;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface VendaRepository extends JpaRepository<Venda, Long> {

    List<Venda> findByUsuarioId(Long usuarioId);

    List<Venda> findByStatus(StatusVenda status);

    List<Venda> findByDataHoraBetween(LocalDateTime inicio, LocalDateTime fim);
}
