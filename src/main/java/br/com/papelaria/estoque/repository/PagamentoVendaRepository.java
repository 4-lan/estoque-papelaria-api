package br.com.papelaria.estoque.repository;

import br.com.papelaria.estoque.entity.PagamentoVenda;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PagamentoVendaRepository extends JpaRepository<PagamentoVenda, Long> {
}
