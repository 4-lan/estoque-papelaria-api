
package br.com.papelaria.estoque.repository;

import br.com.papelaria.estoque.entity.Produto;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {

    boolean existsByCategoriaId(Long categoriaId);

    @Query("""
            SELECT p FROM Produto p
            WHERE p.ativo = true
            AND p.quantidadeEstoque <= p.estoqueMinimo
            """)
    List<Produto> buscarProdutosComEstoqueBaixo();

    List<Produto> findByNomeContainingIgnoreCaseAndAtivoTrue(String nome);

    List<Produto> findByCategoriaIdAndAtivoTrue(Long categoriaId);

    long countBy();

    long countByAtivoTrue();

    @Query("""
            SELECT COUNT(p) FROM Produto p
            WHERE p.ativo = true
            AND p.quantidadeEstoque <= p.estoqueMinimo
            """)
    long contarProdutosComEstoqueBaixo();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Produto p WHERE p.id = :id")
    Optional<Produto> findByIdForUpdate(@Param("id") Long id);
}
