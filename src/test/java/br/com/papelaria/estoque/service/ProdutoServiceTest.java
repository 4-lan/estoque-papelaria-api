package br.com.papelaria.estoque.service;

import br.com.papelaria.estoque.dto.request.ProdutoRequestDto;
import br.com.papelaria.estoque.dto.response.EstoqueResumoResponseDto;
import br.com.papelaria.estoque.dto.response.ProdutoResponseDto;
import br.com.papelaria.estoque.dto.update.ProdutoUpdateDto;
import br.com.papelaria.estoque.entity.Categoria;
import br.com.papelaria.estoque.entity.Produto;
import br.com.papelaria.estoque.exception.CategoryNotFoundException;
import br.com.papelaria.estoque.exception.ProdutoNotFoundException;
import br.com.papelaria.estoque.repository.CategoriaRepository;
import br.com.papelaria.estoque.repository.ProdutoRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProdutoServiceTest {

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @InjectMocks
    private ProdutoService produtoService;

    private Categoria criarCategoria(Long id, String nome) {

        Categoria categoria = new Categoria();

        categoria.setId(id);
        categoria.setNome(nome);
        categoria.setDescricao("Categoria de teste.");

        return categoria;
    }

    private Produto criarProduto(
            Long id,
            String nome,
            String codigo,
            String precoCusto,
            String precoVenda,
            Integer estoque,
            Integer estoqueMinimo,
            boolean ativo,
            Categoria categoria
    ) {

        Produto produto = new Produto();

        produto.setId(id);
        produto.setNome(nome);
        produto.setDescricao("Produto de teste.");
        produto.setCodigo(codigo);
        produto.setPrecoCusto(new BigDecimal(precoCusto));
        produto.setPrecoVenda(new BigDecimal(precoVenda));
        produto.setQuantidadeEstoque(estoque);
        produto.setEstoqueMinimo(estoqueMinimo);
        produto.setAtivo(ativo);
        produto.setCategoria(categoria);

        return produto;
    }

    @Test
    void deveCriarProdutoComSucesso() {

        // Arrange
        Categoria categoria = criarCategoria(
                1L, "Papelaria"
        );

        ProdutoRequestDto request = new ProdutoRequestDto(
                "Caderno",
                "Caderno universitário.",
                "CAD-001",
                new BigDecimal("8.00"),
                new BigDecimal("15.00"),
                5,
                1L
        );

        when(categoriaRepository.findById(1L))
                .thenReturn(Optional.of(categoria));

        when(produtoRepository.save(any(Produto.class)))
                .thenAnswer(invocation -> {

                    Produto produto = invocation.getArgument(0);

                    produto.setId(1L);

                    return produto;
                });

        // Act
        ProdutoResponseDto resultado =
                produtoService.criarProduto(request);

        // Assert
        assertNotNull(resultado);

        assertEquals(1L, resultado.id());
        assertEquals("Caderno", resultado.nome());
        assertEquals("Caderno universitário.", resultado.descricao());
        assertEquals("CAD-001", resultado.codigo());
        assertEquals(new BigDecimal("15.00"), resultado.precoVenda());
        assertEquals(0, resultado.quantidadeEstoque());
        assertEquals(5, resultado.estoqueMinimo());
        assertTrue(resultado.ativo());
        assertEquals(1L, resultado.categoriaId());
        assertEquals("Papelaria", resultado.categoriaNome());

        verify(categoriaRepository, times(1))
                .findById(1L);

        ArgumentCaptor<Produto> captor =
                ArgumentCaptor.forClass(Produto.class);

        verify(produtoRepository, times(1))
                .save(captor.capture());

        Produto produtoSalvo = captor.getValue();

        assertEquals("Caderno", produtoSalvo.getNome());
        assertEquals("CAD-001", produtoSalvo.getCodigo());

        assertEquals(
                new BigDecimal("8.00"),
                produtoSalvo.getPrecoCusto()
        );

        assertEquals(
                new BigDecimal("15.00"),
                produtoSalvo.getPrecoVenda()
        );

        assertEquals(0, produtoSalvo.getQuantidadeEstoque());
        assertEquals(5, produtoSalvo.getEstoqueMinimo());
        assertTrue(produtoSalvo.getAtivo());

        assertSame(categoria, produtoSalvo.getCategoria());

        verifyNoMoreInteractions(
                produtoRepository,
                categoriaRepository
        );
    }

    @Test
    void deveImpedirCriacaoDeProdutoComCategoriaInexistente() {

        // Arrange
        ProdutoRequestDto request = new ProdutoRequestDto(
                "Caderno",
                "Caderno universitário.",
                "CAD-001",
                new BigDecimal("8.00"),
                new BigDecimal("15.00"),
                5,
                999L
        );

        when(categoriaRepository.findById(999L))
                .thenReturn(Optional.empty());

        // Act e Assert
        CategoryNotFoundException exception = assertThrows(
                CategoryNotFoundException.class,
                () -> produtoService.criarProduto(request)
        );

        assertEquals(
                "Categoria não encontrada.",
                exception.getMessage()
        );

        verify(categoriaRepository, times(1))
                .findById(999L);

        verifyNoInteractions(produtoRepository);

        verifyNoMoreInteractions(categoriaRepository);
    }

    @Test
    void deveListarTodosOsProdutosComSucesso() {

        // Arrange
        Categoria categoria = criarCategoria(
                1L, "Papelaria"
        );

        Produto caderno = criarProduto(
                1L,
                "Caderno",
                "CAD-001",
                "8.00",
                "15.00",
                20,
                5,
                true,
                categoria
        );

        Produto caneta = criarProduto(
                2L,
                "Caneta",
                "CAN-001",
                "2.00",
                "5.00",
                10,
                3,
                false,
                categoria
        );

        when(produtoRepository.findAll())
                .thenReturn(List.of(caderno, caneta));

        // Act
        List<ProdutoResponseDto> resultado =
                produtoService.listarProdutos();

        // Assert
        assertNotNull(resultado);

        assertEquals(2, resultado.size());

        ProdutoResponseDto primeiro = resultado.get(0);

        assertEquals(1L, primeiro.id());
        assertEquals("Caderno", primeiro.nome());
        assertEquals("Produto de teste.", primeiro.descricao());
        assertEquals("CAD-001", primeiro.codigo());
        assertEquals(new BigDecimal("15.00"), primeiro.precoVenda());
        assertEquals(20, primeiro.quantidadeEstoque());
        assertEquals(5, primeiro.estoqueMinimo());
        assertTrue(primeiro.ativo());
        assertEquals(1L, primeiro.categoriaId());
        assertEquals("Papelaria", primeiro.categoriaNome());

        ProdutoResponseDto segundo = resultado.get(1);

        assertEquals(2L, segundo.id());
        assertEquals("Caneta", segundo.nome());
        assertEquals("Produto de teste.", segundo.descricao());
        assertEquals("CAN-001", segundo.codigo());
        assertEquals(new BigDecimal("5.00"), segundo.precoVenda());
        assertEquals(10, segundo.quantidadeEstoque());
        assertEquals(3, segundo.estoqueMinimo());
        assertFalse(segundo.ativo());
        assertEquals(1L, segundo.categoriaId());
        assertEquals("Papelaria", segundo.categoriaNome());

        verify(produtoRepository, times(1))
                .findAll();

        verifyNoInteractions(categoriaRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveRetornarListaVaziaQuandoNaoExistiremProdutos() {

        // Arrange
        when(produtoRepository.findAll())
                .thenReturn(List.of());

        // Act
        List<ProdutoResponseDto> resultado =
                produtoService.listarProdutos();

        // Assert
        assertNotNull(resultado);

        assertTrue(resultado.isEmpty());

        verify(produtoRepository, times(1))
                .findAll();

        verifyNoInteractions(categoriaRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveBuscarProdutoPorIdComSucesso() {

        // Arrange
        Categoria categoria = criarCategoria(
                1L, "Papelaria"
        );

        Produto produto = criarProduto(
                1L,
                "Caderno",
                "CAD-001",
                "8.00",
                "15.00",
                20,
                5,
                true,
                categoria
        );

        when(produtoRepository.findById(1L))
                .thenReturn(Optional.of(produto));

        // Act
        ProdutoResponseDto resultado =
                produtoService.buscarProdutoPorId(1L);

        // Assert
        assertNotNull(resultado);

        assertEquals(1L, resultado.id());
        assertEquals("Caderno", resultado.nome());
        assertEquals("Produto de teste.", resultado.descricao());
        assertEquals("CAD-001", resultado.codigo());
        assertEquals(new BigDecimal("15.00"), resultado.precoVenda());
        assertEquals(20, resultado.quantidadeEstoque());
        assertEquals(5, resultado.estoqueMinimo());
        assertTrue(resultado.ativo());
        assertEquals(1L, resultado.categoriaId());
        assertEquals("Papelaria", resultado.categoriaNome());

        verify(produtoRepository, times(1))
                .findById(1L);

        verifyNoInteractions(categoriaRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveLancarExcecaoAoBuscarProdutoInexistente() {

        // Arrange
        when(produtoRepository.findById(999L))
                .thenReturn(Optional.empty());

        // Act e Assert
        ProdutoNotFoundException exception = assertThrows(
                ProdutoNotFoundException.class,
                () -> produtoService.buscarProdutoPorId(999L)
        );

        assertEquals(
                "Produto com o id: 999 não encontrado.",
                exception.getMessage()
        );

        verify(produtoRepository, times(1))
                .findById(999L);

        verifyNoInteractions(categoriaRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveListarProdutosComEstoqueBaixoComSucesso() {

        // Arrange
        Categoria categoria = criarCategoria(
                1L, "Papelaria"
        );

        Produto caderno = criarProduto(
                1L,
                "Caderno",
                "CAD-001",
                "8.00",
                "15.00",
                3,
                5,
                true,
                categoria
        );

        Produto caneta = criarProduto(
                2L,
                "Caneta",
                "CAN-001",
                "2.00",
                "5.00",
                10,
                10,
                true,
                categoria
        );

        when(produtoRepository.buscarProdutosComEstoqueBaixo())
                .thenReturn(List.of(caderno, caneta));

        // Act
        List<ProdutoResponseDto> resultado =
                produtoService.listarProdutosComEstoqueBaixo();

        // Assert
        assertNotNull(resultado);

        assertEquals(2, resultado.size());

        ProdutoResponseDto primeiro = resultado.get(0);

        assertEquals(1L, primeiro.id());
        assertEquals("Caderno", primeiro.nome());
        assertEquals("Produto de teste.", primeiro.descricao());
        assertEquals("CAD-001", primeiro.codigo());
        assertEquals(new BigDecimal("15.00"), primeiro.precoVenda());
        assertEquals(3, primeiro.quantidadeEstoque());
        assertEquals(5, primeiro.estoqueMinimo());
        assertTrue(primeiro.ativo());
        assertEquals(1L, primeiro.categoriaId());
        assertEquals("Papelaria", primeiro.categoriaNome());

        ProdutoResponseDto segundo = resultado.get(1);

        assertEquals(2L, segundo.id());
        assertEquals("Caneta", segundo.nome());
        assertEquals("Produto de teste.", segundo.descricao());
        assertEquals("CAN-001", segundo.codigo());
        assertEquals(new BigDecimal("5.00"), segundo.precoVenda());
        assertEquals(10, segundo.quantidadeEstoque());
        assertEquals(10, segundo.estoqueMinimo());
        assertTrue(segundo.ativo());
        assertEquals(1L, segundo.categoriaId());
        assertEquals("Papelaria", segundo.categoriaNome());

        verify(produtoRepository, times(1))
                .buscarProdutosComEstoqueBaixo();

        verifyNoInteractions(categoriaRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveRetornarListaVaziaQuandoNaoExistiremProdutosComEstoqueBaixo() {

        // Arrange
        when(produtoRepository.buscarProdutosComEstoqueBaixo())
                .thenReturn(List.of());

        // Act
        List<ProdutoResponseDto> resultado =
                produtoService.listarProdutosComEstoqueBaixo();

        // Assert
        assertNotNull(resultado);

        assertTrue(resultado.isEmpty());

        verify(produtoRepository, times(1))
                .buscarProdutosComEstoqueBaixo();

        verifyNoInteractions(categoriaRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveBuscarProdutosPorNomeComSucesso() {

        // Arrange
        Categoria categoria = criarCategoria(
                1L, "Papelaria"
        );

        Produto caderno = criarProduto(
                1L,
                "Caderno Universitário",
                "CAD-001",
                "8.00",
                "15.00",
                20,
                5,
                true,
                categoria
        );

        Produto caderneta = criarProduto(
                2L,
                "Caderneta",
                "CAD-002",
                "3.00",
                "7.00",
                15,
                5,
                true,
                categoria
        );

        when(produtoRepository
                .findByNomeContainingIgnoreCaseAndAtivoTrue("cad"))
                .thenReturn(List.of(caderno, caderneta));

        // Act
        List<ProdutoResponseDto> resultado =
                produtoService.buscarProdutosPorNome("cad");

        // Assert
        assertNotNull(resultado);

        assertEquals(2, resultado.size());

        ProdutoResponseDto primeiro = resultado.get(0);

        assertEquals(1L, primeiro.id());
        assertEquals("Caderno Universitário", primeiro.nome());
        assertEquals("Produto de teste.", primeiro.descricao());
        assertEquals("CAD-001", primeiro.codigo());
        assertEquals(new BigDecimal("15.00"), primeiro.precoVenda());
        assertEquals(20, primeiro.quantidadeEstoque());
        assertEquals(5, primeiro.estoqueMinimo());
        assertTrue(primeiro.ativo());
        assertEquals(1L, primeiro.categoriaId());
        assertEquals("Papelaria", primeiro.categoriaNome());

        ProdutoResponseDto segundo = resultado.get(1);

        assertEquals(2L, segundo.id());
        assertEquals("Caderneta", segundo.nome());
        assertEquals("Produto de teste.", segundo.descricao());
        assertEquals("CAD-002", segundo.codigo());
        assertEquals(new BigDecimal("7.00"), segundo.precoVenda());
        assertEquals(15, segundo.quantidadeEstoque());
        assertEquals(5, segundo.estoqueMinimo());
        assertTrue(segundo.ativo());
        assertEquals(1L, segundo.categoriaId());
        assertEquals("Papelaria", segundo.categoriaNome());

        verify(produtoRepository, times(1))
                .findByNomeContainingIgnoreCaseAndAtivoTrue("cad");

        verifyNoInteractions(categoriaRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveRetornarListaVaziaQuandoNomeNaoPossuirResultados() {

        // Arrange
        when(produtoRepository
                .findByNomeContainingIgnoreCaseAndAtivoTrue("xyz"))
                .thenReturn(List.of());

        // Act
        List<ProdutoResponseDto> resultado =
                produtoService.buscarProdutosPorNome("xyz");

        // Assert
        assertNotNull(resultado);

        assertTrue(resultado.isEmpty());

        verify(produtoRepository, times(1))
                .findByNomeContainingIgnoreCaseAndAtivoTrue("xyz");

        verifyNoInteractions(categoriaRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveBuscarProdutosPorCategoriaComSucesso() {

        // Arrange
        Categoria categoria = criarCategoria(
                1L, "Papelaria"
        );

        Produto caderno = criarProduto(
                1L,
                "Caderno",
                "CAD-001",
                "8.00",
                "15.00",
                20,
                5,
                true,
                categoria
        );

        Produto caneta = criarProduto(
                2L,
                "Caneta",
                "CAN-001",
                "2.00",
                "5.00",
                30,
                10,
                true,
                categoria
        );

        when(produtoRepository
                .findByCategoriaIdAndAtivoTrue(1L))
                .thenReturn(List.of(caderno, caneta));

        // Act
        List<ProdutoResponseDto> resultado =
                produtoService.buscarProdutosPorCategoria(1L);

        // Assert
        assertNotNull(resultado);

        assertEquals(2, resultado.size());

        ProdutoResponseDto primeiro = resultado.get(0);

        assertEquals(1L, primeiro.id());
        assertEquals("Caderno", primeiro.nome());
        assertEquals("Produto de teste.", primeiro.descricao());
        assertEquals("CAD-001", primeiro.codigo());
        assertEquals(new BigDecimal("15.00"), primeiro.precoVenda());
        assertEquals(20, primeiro.quantidadeEstoque());
        assertEquals(5, primeiro.estoqueMinimo());
        assertTrue(primeiro.ativo());
        assertEquals(1L, primeiro.categoriaId());
        assertEquals("Papelaria", primeiro.categoriaNome());

        ProdutoResponseDto segundo = resultado.get(1);

        assertEquals(2L, segundo.id());
        assertEquals("Caneta", segundo.nome());
        assertEquals("Produto de teste.", segundo.descricao());
        assertEquals("CAN-001", segundo.codigo());
        assertEquals(new BigDecimal("5.00"), segundo.precoVenda());
        assertEquals(30, segundo.quantidadeEstoque());
        assertEquals(10, segundo.estoqueMinimo());
        assertTrue(segundo.ativo());
        assertEquals(1L, segundo.categoriaId());
        assertEquals("Papelaria", segundo.categoriaNome());

        verify(produtoRepository, times(1))
                .findByCategoriaIdAndAtivoTrue(1L);

        verifyNoInteractions(categoriaRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveRetornarListaVaziaQuandoCategoriaNaoPossuirProdutos() {

        // Arrange
        when(produtoRepository
                .findByCategoriaIdAndAtivoTrue(2L))
                .thenReturn(List.of());

        // Act
        List<ProdutoResponseDto> resultado =
                produtoService.buscarProdutosPorCategoria(2L);

        // Assert
        assertNotNull(resultado);

        assertTrue(resultado.isEmpty());

        verify(produtoRepository, times(1))
                .findByCategoriaIdAndAtivoTrue(2L);

        verifyNoInteractions(categoriaRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveGerarResumoEstoqueCorretamente() {

        // Arrange
        Categoria categoria = criarCategoria(
                1L, "Papelaria"
        );

        Produto caderno = criarProduto(
                1L,
                "Caderno",
                "CAD-001",
                "8.00",
                "15.00",
                20,
                5,
                true,
                categoria
        );

        Produto caneta = criarProduto(
                2L,
                "Caneta",
                "CAN-001",
                "2.00",
                "5.00",
                3,
                5,
                true,
                categoria
        );

        Produto borracha = criarProduto(
                3L,
                "Borracha",
                "BOR-001",
                "1.00",
                "3.00",
                50,
                10,
                false,
                categoria
        );

        when(produtoRepository.countBy())
                .thenReturn(3L);

        when(produtoRepository.countByAtivoTrue())
                .thenReturn(2L);

        when(produtoRepository.contarProdutosComEstoqueBaixo())
                .thenReturn(1L);

        when(produtoRepository.findAll())
                .thenReturn(List.of(caderno, caneta, borracha));

        // Act
        EstoqueResumoResponseDto resultado =
                produtoService.gerarResumoEstoque();

        // Assert
        assertNotNull(resultado);

        assertEquals(3L, resultado.totalProdutos());
        assertEquals(2L, resultado.totalProdutosAtivos());
        assertEquals(1L, resultado.produtosEstoqueBaixo());

        assertEquals(
                0,
                new BigDecimal("166.00")
                        .compareTo(resultado.valorTotalEstoque())
        );

        verify(produtoRepository).countBy();

        verify(produtoRepository).countByAtivoTrue();

        verify(produtoRepository)
                .contarProdutosComEstoqueBaixo();

        verify(produtoRepository).findAll();

        verifyNoInteractions(categoriaRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveGerarResumoEstoqueZeradoQuandoNaoExistiremProdutos() {

        // Arrange
        when(produtoRepository.countBy())
                .thenReturn(0L);

        when(produtoRepository.countByAtivoTrue())
                .thenReturn(0L);

        when(produtoRepository.contarProdutosComEstoqueBaixo())
                .thenReturn(0L);

        when(produtoRepository.findAll())
                .thenReturn(List.of());

        // Act
        EstoqueResumoResponseDto resultado =
                produtoService.gerarResumoEstoque();

        // Assert
        assertNotNull(resultado);

        assertEquals(0L, resultado.totalProdutos());
        assertEquals(0L, resultado.totalProdutosAtivos());
        assertEquals(0L, resultado.produtosEstoqueBaixo());

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(
                        resultado.valorTotalEstoque()
                )
        );

        verify(produtoRepository).countBy();

        verify(produtoRepository).countByAtivoTrue();

        verify(produtoRepository)
                .contarProdutosComEstoqueBaixo();

        verify(produtoRepository).findAll();

        verifyNoInteractions(categoriaRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveDesconsiderarProdutosInativosNoValorTotalEstoque() {

        // Arrange
        Categoria categoria = criarCategoria(
                1L, "Papelaria"
        );

        Produto caderno = criarProduto(
                1L,
                "Caderno",
                "CAD-001",
                "8.00",
                "15.00",
                20,
                5,
                false,
                categoria
        );

        Produto caneta = criarProduto(
                2L,
                "Caneta",
                "CAN-001",
                "2.00",
                "5.00",
                3,
                5,
                false,
                categoria
        );

        when(produtoRepository.countBy())
                .thenReturn(2L);

        when(produtoRepository.countByAtivoTrue())
                .thenReturn(0L);

        when(produtoRepository.contarProdutosComEstoqueBaixo())
                .thenReturn(0L);

        when(produtoRepository.findAll())
                .thenReturn(List.of(caderno, caneta));

        // Act
        EstoqueResumoResponseDto resultado =
                produtoService.gerarResumoEstoque();

        // Assert
        assertNotNull(resultado);

        assertEquals(2L, resultado.totalProdutos());
        assertEquals(0L, resultado.totalProdutosAtivos());
        assertEquals(0L, resultado.produtosEstoqueBaixo());

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(
                        resultado.valorTotalEstoque()
                )
        );

        verify(produtoRepository).countBy();

        verify(produtoRepository).countByAtivoTrue();

        verify(produtoRepository)
                .contarProdutosComEstoqueBaixo();

        verify(produtoRepository).findAll();

        verifyNoInteractions(categoriaRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveAtualizarProdutoPreservandoEstoqueEEstadoDeAtividade() {

        // Arrange
        Categoria categoriaOriginal = criarCategoria(
                1L, "Papelaria"
        );

        Categoria novaCategoria = criarCategoria(
                2L, "Material Escolar"
        );

        Produto produto = criarProduto(
                1L,
                "Caderno",
                "CAD-001",
                "8.00",
                "15.00",
                30,
                5,
                false,
                categoriaOriginal
        );

        ProdutoUpdateDto dto = new ProdutoUpdateDto(
                "Caderno Premium",
                "Caderno de capa dura.",
                "CAD-002",
                new BigDecimal("10.00"),
                new BigDecimal("20.00"),
                10,
                2L
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        when(categoriaRepository.findById(2L))
                .thenReturn(Optional.of(novaCategoria));

        when(produtoRepository.save(any(Produto.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0)
                );

        // Act
        ProdutoResponseDto resultado =
                produtoService.atualizarProduto(1L, dto);

        // Assert
        assertNotNull(resultado);

        assertEquals(1L, resultado.id());
        assertEquals("Caderno Premium", resultado.nome());
        assertEquals("Caderno de capa dura.", resultado.descricao());
        assertEquals("CAD-002", resultado.codigo());

        assertEquals(
                new BigDecimal("20.00"),
                resultado.precoVenda()
        );

        assertEquals(30, resultado.quantidadeEstoque());
        assertEquals(10, resultado.estoqueMinimo());
        assertFalse(resultado.ativo());
        assertEquals(2L, resultado.categoriaId());
        assertEquals("Material Escolar", resultado.categoriaNome());

        verify(produtoRepository)
                .findByIdForUpdate(1L);

        verify(categoriaRepository)
                .findById(2L);

        ArgumentCaptor<Produto> captor =
                ArgumentCaptor.forClass(Produto.class);

        verify(produtoRepository)
                .save(captor.capture());

        Produto produtoSalvo = captor.getValue();

        assertSame(produto, produtoSalvo);

        assertEquals(1L, produtoSalvo.getId());
        assertEquals("Caderno Premium", produtoSalvo.getNome());
        assertEquals("Caderno de capa dura.", produtoSalvo.getDescricao());
        assertEquals("CAD-002", produtoSalvo.getCodigo());

        assertEquals(
                new BigDecimal("10.00"),
                produtoSalvo.getPrecoCusto()
        );

        assertEquals(
                new BigDecimal("20.00"),
                produtoSalvo.getPrecoVenda()
        );

        assertEquals(30, produtoSalvo.getQuantidadeEstoque());
        assertEquals(10, produtoSalvo.getEstoqueMinimo());
        assertFalse(produtoSalvo.getAtivo());

        assertSame(novaCategoria, produtoSalvo.getCategoria());

        verifyNoMoreInteractions(
                produtoRepository,
                categoriaRepository
        );
    }

    @Test
    void deveImpedirAtualizacaoDeProdutoInexistente() {

        // Arrange
        ProdutoUpdateDto dto = new ProdutoUpdateDto(
                "Caderno Premium",
                "Caderno de capa dura.",
                "CAD-002",
                new BigDecimal("10.00"),
                new BigDecimal("20.00"),
                10,
                1L
        );

        when(produtoRepository.findByIdForUpdate(999L))
                .thenReturn(Optional.empty());

        // Act e Assert
        ProdutoNotFoundException exception = assertThrows(
                ProdutoNotFoundException.class,
                () -> produtoService.atualizarProduto(999L, dto)
        );

        assertEquals(
                "Produto com o id: 999 não encontrado.",
                exception.getMessage()
        );

        verify(produtoRepository)
                .findByIdForUpdate(999L);

        verify(produtoRepository, never())
                .save(any(Produto.class));

        verifyNoInteractions(categoriaRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveImpedirAtualizacaoDeProdutoComCategoriaInexistente() {

        // Arrange
        Categoria categoriaOriginal = criarCategoria(
                1L, "Papelaria"
        );

        Produto produto = criarProduto(
                1L,
                "Caderno",
                "CAD-001",
                "8.00",
                "15.00",
                30,
                5,
                true,
                categoriaOriginal
        );

        ProdutoUpdateDto dto = new ProdutoUpdateDto(
                "Caderno Premium",
                "Caderno de capa dura.",
                "CAD-002",
                new BigDecimal("10.00"),
                new BigDecimal("20.00"),
                10,
                999L
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        when(categoriaRepository.findById(999L))
                .thenReturn(Optional.empty());

        // Act e Assert
        CategoryNotFoundException exception = assertThrows(
                CategoryNotFoundException.class,
                () -> produtoService.atualizarProduto(1L, dto)
        );

        assertEquals(
                "Categoria não encontrada.",
                exception.getMessage()
        );

        // Verificar se os dados originais foram preservados
        assertEquals(1L, produto.getId());
        assertEquals("Caderno", produto.getNome());
        assertEquals("Produto de teste.", produto.getDescricao());
        assertEquals("CAD-001", produto.getCodigo());

        assertEquals(
                new BigDecimal("8.00"),
                produto.getPrecoCusto()
        );

        assertEquals(
                new BigDecimal("15.00"),
                produto.getPrecoVenda()
        );

        assertEquals(30, produto.getQuantidadeEstoque());
        assertEquals(5, produto.getEstoqueMinimo());
        assertTrue(produto.getAtivo());

        assertSame(categoriaOriginal, produto.getCategoria());

        verify(produtoRepository)
                .findByIdForUpdate(1L);

        verify(categoriaRepository)
                .findById(999L);

        verify(produtoRepository, never())
                .save(any(Produto.class));

        verifyNoMoreInteractions(
                produtoRepository,
                categoriaRepository
        );
    }

    @Test
    void deveDesativarProdutoComSucesso() {

        // Arrange
        Categoria categoria = criarCategoria(
                1L, "Papelaria"
        );

        Produto produto = criarProduto(
                1L,
                "Caderno",
                "CAD-001",
                "8.00",
                "15.00",
                30,
                5,
                true,
                categoria
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        // Act
        produtoService.desativarProduto(1L);

        // Assert
        assertFalse(produto.getAtivo());

        ArgumentCaptor<Produto> captor =
                ArgumentCaptor.forClass(Produto.class);

        verify(produtoRepository)
                .findByIdForUpdate(1L);

        verify(produtoRepository)
                .save(captor.capture());

        Produto produtoSalvo = captor.getValue();

        assertSame(produto, produtoSalvo);

        assertEquals(1L, produtoSalvo.getId());
        assertEquals("Caderno", produtoSalvo.getNome());
        assertEquals("Produto de teste.", produtoSalvo.getDescricao());
        assertEquals("CAD-001", produtoSalvo.getCodigo());

        assertEquals(
                new BigDecimal("8.00"),
                produtoSalvo.getPrecoCusto()
        );

        assertEquals(
                new BigDecimal("15.00"),
                produtoSalvo.getPrecoVenda()
        );

        assertEquals(30, produtoSalvo.getQuantidadeEstoque());
        assertEquals(5, produtoSalvo.getEstoqueMinimo());
        assertFalse(produtoSalvo.getAtivo());

        assertSame(categoria, produtoSalvo.getCategoria());

        verify(produtoRepository, never())
                .delete(any(Produto.class));

        verify(produtoRepository, never())
                .deleteById(anyLong());

        verifyNoInteractions(categoriaRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveImpedirDesativacaoDeProdutoInexistente() {

        // Arrange
        when(produtoRepository.findByIdForUpdate(999L))
                .thenReturn(Optional.empty());

        // Act e Assert
        ProdutoNotFoundException exception = assertThrows(
                ProdutoNotFoundException.class,
                () -> produtoService.desativarProduto(999L)
        );

        assertEquals(
                "Produto com o id: 999 não encontrado.",
                exception.getMessage()
        );

        verify(produtoRepository)
                .findByIdForUpdate(999L);

        verify(produtoRepository, never())
                .save(any(Produto.class));

        verify(produtoRepository, never())
                .delete(any(Produto.class));

        verify(produtoRepository, never())
                .deleteById(anyLong());

        verifyNoInteractions(categoriaRepository);

        verifyNoMoreInteractions(produtoRepository);
    }
}