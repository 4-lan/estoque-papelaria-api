package br.com.papelaria.estoque.repository;

import br.com.papelaria.estoque.entity.MovimentacaoEstoque;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface MovimentacaoEstoqueRepository extends JpaRepository<MovimentacaoEstoque, Long> {

    List<MovimentacaoEstoque> findByProdutoIdOrderByDataHoraDesc(Long produtoId);

    List<MovimentacaoEstoque> findByDataHoraBetweenOrderByDataHoraDesc(
            LocalDateTime dataInicial,
            LocalDateTime dataFinal
    );
}
