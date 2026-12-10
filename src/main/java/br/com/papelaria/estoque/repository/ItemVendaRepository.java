package br.com.papelaria.estoque.repository;

import br.com.papelaria.estoque.entity.ItemVenda;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ItemVendaRepository extends JpaRepository<ItemVenda, Long> {
}
