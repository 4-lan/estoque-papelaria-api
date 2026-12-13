package br.com.papelaria.estoque.service;

import br.com.papelaria.estoque.dto.request.ProdutoRequestDto;
import br.com.papelaria.estoque.dto.response.EstoqueResumoResponseDto;
import br.com.papelaria.estoque.dto.response.ProdutoAdminResponseDto;
import br.com.papelaria.estoque.dto.response.ProdutoResponseDto;
import br.com.papelaria.estoque.dto.update.ProdutoUpdateDto;
import br.com.papelaria.estoque.entity.Categoria;
import br.com.papelaria.estoque.entity.Produto;
import br.com.papelaria.estoque.exception.CategoryNotFoundException;
import br.com.papelaria.estoque.exception.ProdutoNotFoundException;
import br.com.papelaria.estoque.repository.CategoriaRepository;
import br.com.papelaria.estoque.repository.ProdutoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProdutoService {

    private final ProdutoRepository produtoRepository;
    private final CategoriaRepository categoriaRepository;

    private ProdutoAdminResponseDto converterParaAdminResponse(Produto produto) {

        return new ProdutoAdminResponseDto(
                produto.getId(),
                produto.getNome(),
                produto.getDescricao(),
                produto.getCodigo(),
                produto.getPrecoCusto(),
                produto.getPrecoVenda(),
                produto.getQuantidadeEstoque(),
                produto.getEstoqueMinimo(),
                produto.getAtivo(),
                produto.getCategoria().getId(),
                produto.getCategoria().getNome()
        );
    }

    @Transactional(readOnly = true)
    public ProdutoAdminResponseDto buscarProdutoAdminPorId(Long id) {

        Produto produto = produtoRepository.findById(id)
                .orElseThrow(() -> new ProdutoNotFoundException(
                        "Produto com o id: " + id + " não encontrado."
                ));

        return converterParaAdminResponse(produto);
    }

    private ProdutoResponseDto converterParaResponse(Produto produto) {
        return new ProdutoResponseDto(
                produto.getId(),
                produto.getNome(),
                produto.getDescricao(),
                produto.getCodigo(),
                produto.getPrecoVenda(),
                produto.getQuantidadeEstoque(),
                produto.getEstoqueMinimo(),
                produto.getAtivo(),
                produto.getCategoria().getId(),
                produto.getCategoria().getNome()
        );
    }

    @Transactional
    public ProdutoResponseDto criarProduto(ProdutoRequestDto produtoRequestDto) {

        Categoria categoria = categoriaRepository.findById(produtoRequestDto.categoriaId())
                .orElseThrow(() -> new CategoryNotFoundException("Categoria não encontrada."));

        Produto novoProduto = Produto.builder()
                .nome(produtoRequestDto.nome())
                .descricao(produtoRequestDto.descricao())
                .codigo(produtoRequestDto.codigo())
                .precoCusto(produtoRequestDto.precoCusto())
                .precoVenda(produtoRequestDto.precoVenda())
                .estoqueMinimo(produtoRequestDto.estoqueMinimo())
                .categoria(categoria)
                .build();

        Produto produtoSalvo = produtoRepository.save(novoProduto);

        return converterParaResponse(produtoSalvo);
    }

    @Transactional(readOnly = true)
    public List<ProdutoResponseDto> listarProdutos() {
        return produtoRepository.findAll()
                .stream()
                .map(this::converterParaResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProdutoResponseDto buscarProdutoPorId(Long id) {

        Produto produto = produtoRepository.findById(id).orElseThrow(() -> new
                ProdutoNotFoundException("Produto com o id: " + id + " não encontrado."));

        return converterParaResponse(produto);
    }

    @Transactional(readOnly = true)
    public List<ProdutoResponseDto> listarProdutosComEstoqueBaixo() {
        return produtoRepository.buscarProdutosComEstoqueBaixo()
                .stream()
                .map(this::converterParaResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProdutoResponseDto> buscarProdutosPorNome(String nome) {
        return produtoRepository.findByNomeContainingIgnoreCaseAndAtivoTrue(nome)
                .stream()
                .map(this::converterParaResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProdutoResponseDto> buscarProdutosPorCategoria(Long categoriaId) {
        return produtoRepository.findByCategoriaIdAndAtivoTrue(categoriaId)
                .stream()
                .map(this::converterParaResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public EstoqueResumoResponseDto gerarResumoEstoque() {

        Long totalProdutos = produtoRepository.countBy();

        Long totalProdutosAtivos = produtoRepository.countByAtivoTrue();

        Long produtosEstoqueBaixo = produtoRepository.contarProdutosComEstoqueBaixo();

        BigDecimal valorTotalEstoque = produtoRepository.findAll()
                .stream()
                .filter(Produto::getAtivo)
                .map(produto -> produto.getPrecoCusto()
                        .multiply(BigDecimal.valueOf(produto.getQuantidadeEstoque())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new EstoqueResumoResponseDto(
                totalProdutos,
                totalProdutosAtivos,
                produtosEstoqueBaixo,
                valorTotalEstoque
        );
    }

    @Transactional
    public ProdutoResponseDto atualizarProduto(Long id, ProdutoUpdateDto dto) {

        Produto produto = produtoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ProdutoNotFoundException(
                        "Produto com o id: " + id + " não encontrado."
                ));

        Categoria categoria = categoriaRepository.findById(dto.categoriaId())
                .orElseThrow(() -> new CategoryNotFoundException(
                        "Categoria não encontrada."
                ));

        produto.setNome(dto.nome());
        produto.setDescricao(dto.descricao());
        produto.setCodigo(dto.codigo());
        produto.setPrecoCusto(dto.precoCusto());
        produto.setPrecoVenda(dto.precoVenda());
        produto.setEstoqueMinimo(dto.estoqueMinimo());
        produto.setCategoria(categoria);

        Produto produtoAtualizado = produtoRepository.save(produto);

        return converterParaResponse(produtoAtualizado);
    }

    @Transactional
    public void desativarProduto(Long id) {

        Produto produto = produtoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ProdutoNotFoundException(
                        "Produto com o id: " + id + " não encontrado."
                ));

        produto.setAtivo(false);
        produtoRepository.save(produto);
    }
}
