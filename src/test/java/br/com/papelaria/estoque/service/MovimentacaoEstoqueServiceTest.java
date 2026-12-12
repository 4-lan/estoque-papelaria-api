package br.com.papelaria.estoque.service;

import br.com.papelaria.estoque.dto.request.MovimentacaoRequestDto;
import br.com.papelaria.estoque.dto.response.MovimentacaoResponseDto;
import br.com.papelaria.estoque.entity.MovimentacaoEstoque;
import br.com.papelaria.estoque.entity.Produto;
import br.com.papelaria.estoque.entity.enums.TipoMovimentacao;
import br.com.papelaria.estoque.exception.MovimentacaoNotFoundException;
import br.com.papelaria.estoque.exception.ProdutoNotFoundException;
import br.com.papelaria.estoque.repository.MovimentacaoEstoqueRepository;
import br.com.papelaria.estoque.repository.ProdutoRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MovimentacaoEstoqueServiceTest {

    @Mock
    private MovimentacaoEstoqueRepository movimentacaoEstoqueRepository;

    @Mock
    private ProdutoRepository produtoRepository;

    @InjectMocks
    private MovimentacaoEstoqueService movimentacaoEstoqueService;

    @AfterEach
    void limparContextoSeguranca() {
        SecurityContextHolder.clearContext();
    }

    private void autenticarUsuario(String perfil) {

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        "usuario.teste",
                        null,
                        List.of(
                                new SimpleGrantedAuthority(
                                        "ROLE_" + perfil
                                )
                        )
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }

    private Produto criarProduto(
            Long id,
            String nome,
            Integer estoque,
            boolean ativo) {

        Produto produto = new Produto();

        produto.setId(id);
        produto.setNome(nome);
        produto.setPrecoVenda(new BigDecimal("15.00"));
        produto.setPrecoCusto(new BigDecimal("8.00"));
        produto.setQuantidadeEstoque(estoque);
        produto.setAtivo(ativo);

        return produto;
    }

    @Test
    void deveRegistrarEntradaDeEstoqueComSucesso() {

        // Arrange
        autenticarUsuario("ADMIN");

        Produto produto = criarProduto(
                1L,
                "Caderno",
                20,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        when(movimentacaoEstoqueRepository.save(
                any(MovimentacaoEstoque.class)))
                .thenAnswer(invocation -> {

                    MovimentacaoEstoque movimentacao =
                            invocation.getArgument(0);

                    movimentacao.setId(1L);

                    return movimentacao;
                });

        MovimentacaoRequestDto request =
                new MovimentacaoRequestDto(
                        1L,
                        TipoMovimentacao.ENTRADA,
                        10,
                        "Reposição de estoque."
                );

        // Act
        MovimentacaoResponseDto resultado =
                movimentacaoEstoqueService
                        .registrarMovimentacao(request);

        // Assert
        assertNotNull(resultado);

        assertEquals(30, produto.getQuantidadeEstoque());

        assertEquals(1L, resultado.id());

        assertEquals(1L, resultado.produtoId());

        assertEquals("Caderno", resultado.produtoNome());

        assertEquals(
                TipoMovimentacao.ENTRADA,
                resultado.tipoMovimentacao()
        );

        assertEquals(10, resultado.quantidade());

        assertEquals(
                "Reposição de estoque.",
                resultado.observacao()
        );

        assertNotNull(resultado.dataHora());

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verify(produtoRepository, times(1))
                .save(produto);

        ArgumentCaptor<MovimentacaoEstoque> captor =
                ArgumentCaptor.forClass(MovimentacaoEstoque.class);

        verify(movimentacaoEstoqueRepository, times(1))
                .save(captor.capture());

        MovimentacaoEstoque movimentacaoSalva =
                captor.getValue();

        assertSame(produto, movimentacaoSalva.getProduto());

        assertEquals(
                TipoMovimentacao.ENTRADA,
                movimentacaoSalva.getTipoMovimentacao()
        );

        assertEquals(
                10,
                movimentacaoSalva.getQuantidade()
        );

        assertTrue(produto.getAtivo());

        verifyNoMoreInteractions(
                produtoRepository,
                movimentacaoEstoqueRepository
        );
    }

    @Test
    void deveRegistrarSaidaDeEstoqueComSucesso() {

        // Arrange
        autenticarUsuario("ADMIN");

        Produto produto = criarProduto(
                1L,
                "Caderno",
                20,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        when(movimentacaoEstoqueRepository.save(
                any(MovimentacaoEstoque.class)))
                .thenAnswer(invocation -> {

                    MovimentacaoEstoque movimentacao =
                            invocation.getArgument(0);

                    movimentacao.setId(1L);

                    return movimentacao;
                });

        MovimentacaoRequestDto request =
                new MovimentacaoRequestDto(
                        1L,
                        TipoMovimentacao.SAIDA,
                        5,
                        "Retirada de estoque."
                );

        // Act
        MovimentacaoResponseDto resultado =
                movimentacaoEstoqueService
                        .registrarMovimentacao(request);

        // Assert
        assertNotNull(resultado);

        assertEquals(15, produto.getQuantidadeEstoque());

        assertEquals(1L, resultado.id());

        assertEquals(1L, resultado.produtoId());

        assertEquals("Caderno", resultado.produtoNome());

        assertEquals(
                TipoMovimentacao.SAIDA,
                resultado.tipoMovimentacao()
        );

        assertEquals(5, resultado.quantidade());

        assertEquals(
                "Retirada de estoque.",
                resultado.observacao()
        );

        assertNotNull(resultado.dataHora());

        assertTrue(produto.getAtivo());

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verify(produtoRepository, times(1))
                .save(produto);

        ArgumentCaptor<MovimentacaoEstoque> captor =
                ArgumentCaptor.forClass(MovimentacaoEstoque.class);

        verify(movimentacaoEstoqueRepository, times(1))
                .save(captor.capture());

        MovimentacaoEstoque movimentacaoSalva =
                captor.getValue();

        assertSame(produto, movimentacaoSalva.getProduto());

        assertEquals(
                TipoMovimentacao.SAIDA,
                movimentacaoSalva.getTipoMovimentacao()
        );

        assertEquals(5, movimentacaoSalva.getQuantidade());

        assertEquals(
                "Retirada de estoque.",
                movimentacaoSalva.getObservacao()
        );

        verifyNoMoreInteractions(
                produtoRepository,
                movimentacaoEstoqueRepository
        );
    }

    @Test
    void deveImpedirSaidaComEstoqueInsuficiente() {

        // Arrange
        autenticarUsuario("ADMIN");

        Produto produto = criarProduto(
                1L,
                "Caderno",
                5,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        MovimentacaoRequestDto request =
                new MovimentacaoRequestDto(
                        1L,
                        TipoMovimentacao.SAIDA,
                        8,
                        "Retirada de estoque."
                );

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> movimentacaoEstoqueService
                        .registrarMovimentacao(request)
        );

        assertEquals(
                "Estoque insuficiente. Quantidade disponível: 5",
                exception.getMessage()
        );

        assertEquals(5, produto.getQuantidadeEstoque());

        assertTrue(produto.getAtivo());

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verify(produtoRepository, never())
                .save(any(Produto.class));

        verifyNoInteractions(movimentacaoEstoqueRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveImpedirMovimentacaoDeProdutoInexistente() {

        // Arrange
        autenticarUsuario("ADMIN");

        when(produtoRepository.findByIdForUpdate(999L))
                .thenReturn(Optional.empty());

        MovimentacaoRequestDto request =
                new MovimentacaoRequestDto(
                        999L,
                        TipoMovimentacao.ENTRADA,
                        10,
                        "Reposição de estoque."
                );

        // Act e Assert
        ProdutoNotFoundException exception = assertThrows(
                ProdutoNotFoundException.class,
                () -> movimentacaoEstoqueService
                        .registrarMovimentacao(request)
        );

        assertEquals(
                "Produto com o id: 999 não encontrado.",
                exception.getMessage()
        );

        verify(produtoRepository, times(1))
                .findByIdForUpdate(999L);

        verify(produtoRepository, never())
                .save(any(Produto.class));

        verifyNoInteractions(movimentacaoEstoqueRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveImpedirMovimentacaoDeProdutoInativo() {

        // Arrange
        autenticarUsuario("ADMIN");

        Produto produto = criarProduto(
                1L,
                "Caderno",
                20,
                false
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        MovimentacaoRequestDto request =
                new MovimentacaoRequestDto(
                        1L,
                        TipoMovimentacao.ENTRADA,
                        10,
                        "Reposição de estoque."
                );

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> movimentacaoEstoqueService
                        .registrarMovimentacao(request)
        );

        assertEquals(
                "Não é possível movimentar um produto inativo.",
                exception.getMessage()
        );

        assertEquals(20, produto.getQuantidadeEstoque());

        assertFalse(produto.getAtivo());

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verify(produtoRepository, never())
                .save(any(Produto.class));

        verifyNoInteractions(movimentacaoEstoqueRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveImpedirEntradaDeEstoquePorFuncionario() {

        // Arrange
        autenticarUsuario("FUNCIONARIO");

        MovimentacaoRequestDto request =
                new MovimentacaoRequestDto(
                        1L,
                        TipoMovimentacao.ENTRADA,
                        10,
                        "Reposição de estoque."
                );

        // Act e Assert
        AccessDeniedException exception = assertThrows(
                AccessDeniedException.class,
                () -> movimentacaoEstoqueService
                        .registrarMovimentacao(request)
        );

        assertEquals(
                "Funcionários não podem registrar entradas de estoque.",
                exception.getMessage()
        );

        verifyNoInteractions(
                produtoRepository,
                movimentacaoEstoqueRepository
        );
    }

    @Test
    void devePermitirSaidaDeEstoquePorFuncionario() {

        // Arrange
        autenticarUsuario("FUNCIONARIO");

        Produto produto = criarProduto(
                1L,
                "Caderno",
                10,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        when(movimentacaoEstoqueRepository.save(
                any(MovimentacaoEstoque.class)))
                .thenAnswer(invocation -> {

                    MovimentacaoEstoque movimentacao =
                            invocation.getArgument(0);

                    movimentacao.setId(1L);

                    return movimentacao;
                });

        MovimentacaoRequestDto request =
                new MovimentacaoRequestDto(
                        1L,
                        TipoMovimentacao.SAIDA,
                        10,
                        "Retirada realizada pelo funcionário."
                );

        // Act
        MovimentacaoResponseDto resultado =
                movimentacaoEstoqueService
                        .registrarMovimentacao(request);

        // Assert
        assertNotNull(resultado);

        assertEquals(0, produto.getQuantidadeEstoque());

        assertTrue(produto.getAtivo());

        assertEquals(1L, resultado.id());

        assertEquals(1L, resultado.produtoId());

        assertEquals("Caderno", resultado.produtoNome());

        assertEquals(
                TipoMovimentacao.SAIDA,
                resultado.tipoMovimentacao()
        );

        assertEquals(10, resultado.quantidade());

        assertEquals(
                "Retirada realizada pelo funcionário.",
                resultado.observacao()
        );

        assertNotNull(resultado.dataHora());

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verify(produtoRepository, times(1))
                .save(produto);

        ArgumentCaptor<MovimentacaoEstoque> captor =
                ArgumentCaptor.forClass(MovimentacaoEstoque.class);

        verify(movimentacaoEstoqueRepository, times(1))
                .save(captor.capture());

        MovimentacaoEstoque movimentacaoSalva =
                captor.getValue();

        assertSame(produto, movimentacaoSalva.getProduto());

        assertEquals(
                TipoMovimentacao.SAIDA,
                movimentacaoSalva.getTipoMovimentacao()
        );

        assertEquals(10, movimentacaoSalva.getQuantidade());

        verifyNoMoreInteractions(
                produtoRepository,
                movimentacaoEstoqueRepository
        );
    }

    @Test
    void deveEstornarEstoqueVendaComSucesso() {

        // Arrange
        autenticarUsuario("ADMIN");

        Produto produto = criarProduto(
                1L,
                "Caderno",
                15,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        // Act
        movimentacaoEstoqueService.estornarEstoqueVenda(
                1L,
                5,
                100L
        );

        // Assert
        assertEquals(20, produto.getQuantidadeEstoque());

        assertTrue(produto.getAtivo());

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verify(produtoRepository, times(1))
                .save(produto);

        ArgumentCaptor<MovimentacaoEstoque> captor =
                ArgumentCaptor.forClass(MovimentacaoEstoque.class);

        verify(movimentacaoEstoqueRepository, times(1))
                .save(captor.capture());

        MovimentacaoEstoque movimentacaoSalva =
                captor.getValue();

        assertSame(produto, movimentacaoSalva.getProduto());

        assertEquals(
                TipoMovimentacao.ENTRADA,
                movimentacaoSalva.getTipoMovimentacao()
        );

        assertEquals(5, movimentacaoSalva.getQuantidade());

        assertEquals(
                "Estorno referente ao cancelamento da venda #100",
                movimentacaoSalva.getObservacao()
        );

        assertNotNull(movimentacaoSalva.getDataHora());

        verifyNoMoreInteractions(
                produtoRepository,
                movimentacaoEstoqueRepository
        );
    }

    @Test
    void deveEstornarEstoqueDeProdutoInativoSemReativaLo() {

        // Arrange
        autenticarUsuario("ADMIN");

        Produto produto = criarProduto(
                1L,
                "Caderno",
                10,
                false
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        // Act
        movimentacaoEstoqueService.estornarEstoqueVenda(
                1L,
                5,
                100L
        );

        // Assert
        assertEquals(15, produto.getQuantidadeEstoque());

        assertFalse(produto.getAtivo());

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verify(produtoRepository, times(1))
                .save(produto);

        ArgumentCaptor<MovimentacaoEstoque> captor =
                ArgumentCaptor.forClass(MovimentacaoEstoque.class);

        verify(movimentacaoEstoqueRepository, times(1))
                .save(captor.capture());

        MovimentacaoEstoque movimentacaoSalva =
                captor.getValue();

        assertSame(produto, movimentacaoSalva.getProduto());

        assertEquals(
                TipoMovimentacao.ENTRADA,
                movimentacaoSalva.getTipoMovimentacao()
        );

        assertEquals(5, movimentacaoSalva.getQuantidade());

        assertEquals(
                "Estorno referente ao cancelamento da venda #100",
                movimentacaoSalva.getObservacao()
        );

        assertNotNull(movimentacaoSalva.getDataHora());

        verifyNoMoreInteractions(
                produtoRepository,
                movimentacaoEstoqueRepository
        );
    }

    @Test
    void deveImpedirEstornoComQuantidadeNula() {

        // Arrange
        autenticarUsuario("ADMIN");

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> movimentacaoEstoqueService
                        .estornarEstoqueVenda(1L, null, 100L)
        );

        assertEquals(
                "A quantidade de estorno deve ser positiva.",
                exception.getMessage()
        );

        verifyNoInteractions(
                produtoRepository,
                movimentacaoEstoqueRepository
        );
    }

    @Test
    void deveImpedirEstornoComQuantidadeNaoPositiva() {

        // Arrange
        autenticarUsuario("ADMIN");

        // Act e Assert
        IllegalArgumentException exceptionZero = assertThrows(
                IllegalArgumentException.class,
                () -> movimentacaoEstoqueService
                        .estornarEstoqueVenda(1L, 0, 100L)
        );

        assertEquals(
                "A quantidade de estorno deve ser positiva.",
                exceptionZero.getMessage()
        );

        IllegalArgumentException exceptionNegativa = assertThrows(
                IllegalArgumentException.class,
                () -> movimentacaoEstoqueService
                        .estornarEstoqueVenda(1L, -5, 100L)
        );

        assertEquals(
                "A quantidade de estorno deve ser positiva.",
                exceptionNegativa.getMessage()
        );

        verifyNoInteractions(
                produtoRepository,
                movimentacaoEstoqueRepository
        );
    }

    @Test
    void deveImpedirEstornoDeProdutoInexistente() {

        // Arrange
        autenticarUsuario("ADMIN");

        when(produtoRepository.findByIdForUpdate(999L))
                .thenReturn(Optional.empty());

        // Act e Assert
        ProdutoNotFoundException exception = assertThrows(
                ProdutoNotFoundException.class,
                () -> movimentacaoEstoqueService
                        .estornarEstoqueVenda(999L, 5, 100L)
        );

        assertEquals(
                "Produto com o id: 999 não encontrado.",
                exception.getMessage()
        );

        verify(produtoRepository, times(1))
                .findByIdForUpdate(999L);

        verify(produtoRepository, never())
                .save(any(Produto.class));

        verifyNoInteractions(movimentacaoEstoqueRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveImpedirEstornoQueExcedaLimiteDeEstoque() {

        // Arrange
        autenticarUsuario("ADMIN");

        Produto produto = criarProduto(
                1L,
                "Caderno",
                Integer.MAX_VALUE,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> movimentacaoEstoqueService
                        .estornarEstoqueVenda(1L, 1, 100L)
        );

        assertEquals(
                "O estorno excede o limite de estoque permitido.",
                exception.getMessage()
        );

        assertEquals(
                Integer.MAX_VALUE,
                produto.getQuantidadeEstoque()
        );

        assertTrue(produto.getAtivo());

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verify(produtoRepository, never())
                .save(any(Produto.class));

        verifyNoInteractions(movimentacaoEstoqueRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveAjustarEstoqueComAumentoDeQuantidade() {

        // Arrange
        autenticarUsuario("ADMIN");

        Produto produto = criarProduto(
                1L,
                "Caderno",
                20,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        when(movimentacaoEstoqueRepository.save(
                any(MovimentacaoEstoque.class)))
                .thenAnswer(invocation -> {

                    MovimentacaoEstoque movimentacao =
                            invocation.getArgument(0);

                    movimentacao.setId(1L);

                    return movimentacao;
                });

        // Act
        MovimentacaoResponseDto resultado =
                movimentacaoEstoqueService.ajustarEstoque(
                        1L,
                        25,
                        "Ajuste após contagem física."
                );

        // Assert
        assertNotNull(resultado);

        assertEquals(25, produto.getQuantidadeEstoque());

        assertTrue(produto.getAtivo());

        assertEquals(1L, resultado.id());

        assertEquals(1L, resultado.produtoId());

        assertEquals("Caderno", resultado.produtoNome());

        assertEquals(
                TipoMovimentacao.ENTRADA,
                resultado.tipoMovimentacao()
        );

        assertEquals(5, resultado.quantidade());

        assertEquals(
                "Ajuste após contagem física.",
                resultado.observacao()
        );

        assertNotNull(resultado.dataHora());

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verify(produtoRepository, times(1))
                .save(produto);

        ArgumentCaptor<MovimentacaoEstoque> captor =
                ArgumentCaptor.forClass(MovimentacaoEstoque.class);

        verify(movimentacaoEstoqueRepository, times(1))
                .save(captor.capture());

        MovimentacaoEstoque movimentacaoSalva =
                captor.getValue();

        assertSame(produto, movimentacaoSalva.getProduto());

        assertEquals(
                TipoMovimentacao.ENTRADA,
                movimentacaoSalva.getTipoMovimentacao()
        );

        assertEquals(5, movimentacaoSalva.getQuantidade());

        verifyNoMoreInteractions(
                produtoRepository,
                movimentacaoEstoqueRepository
        );
    }

    @Test
    void deveAjustarEstoqueComReducaoDeQuantidade() {

        // Arrange
        autenticarUsuario("ADMIN");

        Produto produto = criarProduto(
                1L,
                "Caderno",
                20,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        when(movimentacaoEstoqueRepository.save(
                any(MovimentacaoEstoque.class)))
                .thenAnswer(invocation -> {

                    MovimentacaoEstoque movimentacao =
                            invocation.getArgument(0);

                    movimentacao.setId(1L);

                    return movimentacao;
                });

        // Act
        MovimentacaoResponseDto resultado =
                movimentacaoEstoqueService.ajustarEstoque(
                        1L,
                        12,
                        "Ajuste após contagem física."
                );

        // Assert
        assertNotNull(resultado);

        assertEquals(12, produto.getQuantidadeEstoque());

        assertTrue(produto.getAtivo());

        assertEquals(1L, resultado.id());

        assertEquals(1L, resultado.produtoId());

        assertEquals("Caderno", resultado.produtoNome());

        assertEquals(
                TipoMovimentacao.SAIDA,
                resultado.tipoMovimentacao()
        );

        assertEquals(8, resultado.quantidade());

        assertEquals(
                "Ajuste após contagem física.",
                resultado.observacao()
        );

        assertNotNull(resultado.dataHora());

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verify(produtoRepository, times(1))
                .save(produto);

        ArgumentCaptor<MovimentacaoEstoque> captor =
                ArgumentCaptor.forClass(MovimentacaoEstoque.class);

        verify(movimentacaoEstoqueRepository, times(1))
                .save(captor.capture());

        MovimentacaoEstoque movimentacaoSalva =
                captor.getValue();

        assertSame(produto, movimentacaoSalva.getProduto());

        assertEquals(
                TipoMovimentacao.SAIDA,
                movimentacaoSalva.getTipoMovimentacao()
        );

        assertEquals(8, movimentacaoSalva.getQuantidade());

        verifyNoMoreInteractions(
                produtoRepository,
                movimentacaoEstoqueRepository
        );
    }

    @Test
    void deveImpedirAjusteDeEstoqueDeProdutoInexistente() {

        // Arrange
        autenticarUsuario("ADMIN");

        when(produtoRepository.findByIdForUpdate(999L))
                .thenReturn(Optional.empty());

        // Act e Assert
        ProdutoNotFoundException exception = assertThrows(
                ProdutoNotFoundException.class,
                () -> movimentacaoEstoqueService.ajustarEstoque(
                        999L,
                        25,
                        "Ajuste após contagem física."
                )
        );

        assertEquals(
                "Produto com o id: 999 não encontrado.",
                exception.getMessage()
        );

        verify(produtoRepository, times(1))
                .findByIdForUpdate(999L);

        verify(produtoRepository, never())
                .save(any(Produto.class));

        verifyNoInteractions(movimentacaoEstoqueRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveImpedirAjusteDeEstoqueDeProdutoInativo() {

        // Arrange
        autenticarUsuario("ADMIN");

        Produto produto = criarProduto(
                1L,
                "Caderno",
                20,
                false
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> movimentacaoEstoqueService.ajustarEstoque(
                        1L,
                        25,
                        "Ajuste após contagem física."
                )
        );

        assertEquals(
                "Não é possível ajustar o estoque de um produto inativo.",
                exception.getMessage()
        );

        assertEquals(20, produto.getQuantidadeEstoque());

        assertFalse(produto.getAtivo());

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verify(produtoRepository, never())
                .save(any(Produto.class));

        verifyNoInteractions(movimentacaoEstoqueRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveImpedirAjusteComQuantidadeContadaNula() {

        // Arrange
        autenticarUsuario("ADMIN");

        Produto produto = criarProduto(
                1L,
                "Caderno",
                20,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> movimentacaoEstoqueService.ajustarEstoque(
                        1L,
                        null,
                        "Ajuste após contagem física."
                )
        );

        assertEquals(
                "A quantidade contada não pode ser negativa ou nula.",
                exception.getMessage()
        );

        assertEquals(20, produto.getQuantidadeEstoque());

        assertTrue(produto.getAtivo());

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verify(produtoRepository, never())
                .save(any(Produto.class));

        verifyNoInteractions(movimentacaoEstoqueRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveImpedirAjusteComQuantidadeContadaNegativa() {

        // Arrange
        autenticarUsuario("ADMIN");

        Produto produto = criarProduto(
                1L,
                "Caderno",
                20,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> movimentacaoEstoqueService.ajustarEstoque(
                        1L,
                        -5,
                        "Ajuste após contagem física."
                )
        );

        assertEquals(
                "A quantidade contada não pode ser negativa ou nula.",
                exception.getMessage()
        );

        assertEquals(20, produto.getQuantidadeEstoque());

        assertTrue(produto.getAtivo());

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verify(produtoRepository, never())
                .save(any(Produto.class));

        verifyNoInteractions(movimentacaoEstoqueRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveImpedirAjusteSemDiferencaDeEstoque() {

        // Arrange
        autenticarUsuario("ADMIN");

        Produto produto = criarProduto(
                1L,
                "Caderno",
                20,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> movimentacaoEstoqueService.ajustarEstoque(
                        1L,
                        20,
                        "Ajuste após contagem física."
                )
        );

        assertEquals(
                "O estoque já corresponde à quantidade contada.",
                exception.getMessage()
        );

        assertEquals(20, produto.getQuantidadeEstoque());

        assertTrue(produto.getAtivo());

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verify(produtoRepository, never())
                .save(any(Produto.class));

        verifyNoInteractions(movimentacaoEstoqueRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveListarTodasAsMovimentacoesComSucesso() {

        // Arrange
        autenticarUsuario("ADMIN");

        Produto caderno = criarProduto(
                1L, "Caderno", 20, true
        );

        Produto caneta = criarProduto(
                2L, "Caneta", 15, true
        );

        LocalDateTime dataHora =
                LocalDateTime.of(2026, 12, 12, 10, 0);

        MovimentacaoEstoque entrada =
                MovimentacaoEstoque.builder()
                        .id(1L)
                        .produto(caderno)
                        .tipoMovimentacao(TipoMovimentacao.ENTRADA)
                        .quantidade(20)
                        .dataHora(dataHora)
                        .observacao("Estoque inicial.")
                        .build();

        MovimentacaoEstoque saida =
                MovimentacaoEstoque.builder()
                        .id(2L)
                        .produto(caneta)
                        .tipoMovimentacao(TipoMovimentacao.SAIDA)
                        .quantidade(5)
                        .dataHora(dataHora.plusHours(1))
                        .observacao("Retirada de estoque.")
                        .build();

        when(movimentacaoEstoqueRepository.findAll())
                .thenReturn(List.of(entrada, saida));

        // Act
        List<MovimentacaoResponseDto> resultado =
                movimentacaoEstoqueService.listarMovimentacoes();

        // Assert
        assertNotNull(resultado);

        assertEquals(2, resultado.size());

        MovimentacaoResponseDto primeira = resultado.get(0);

        assertEquals(1L, primeira.id());
        assertEquals(1L, primeira.produtoId());
        assertEquals("Caderno", primeira.produtoNome());
        assertEquals(TipoMovimentacao.ENTRADA,
                primeira.tipoMovimentacao());
        assertEquals(20, primeira.quantidade());
        assertEquals(dataHora, primeira.dataHora());
        assertEquals("Estoque inicial.", primeira.observacao());

        MovimentacaoResponseDto segunda = resultado.get(1);

        assertEquals(2L, segunda.id());
        assertEquals(2L, segunda.produtoId());
        assertEquals("Caneta", segunda.produtoNome());
        assertEquals(TipoMovimentacao.SAIDA,
                segunda.tipoMovimentacao());
        assertEquals(5, segunda.quantidade());
        assertEquals(dataHora.plusHours(1), segunda.dataHora());
        assertEquals("Retirada de estoque.", segunda.observacao());

        verify(movimentacaoEstoqueRepository, times(1))
                .findAll();

        verifyNoInteractions(produtoRepository);

        verifyNoMoreInteractions(movimentacaoEstoqueRepository);
    }

    @Test
    void deveRetornarListaVaziaQuandoNaoExistiremMovimentacoes() {

        // Arrange
        autenticarUsuario("ADMIN");

        when(movimentacaoEstoqueRepository.findAll())
                .thenReturn(List.of());

        // Act
        List<MovimentacaoResponseDto> resultado =
                movimentacaoEstoqueService.listarMovimentacoes();

        // Assert
        assertNotNull(resultado);

        assertTrue(resultado.isEmpty());

        verify(movimentacaoEstoqueRepository, times(1))
                .findAll();

        verifyNoInteractions(produtoRepository);

        verifyNoMoreInteractions(movimentacaoEstoqueRepository);
    }

    @Test
    void deveBuscarMovimentacaoPorIdComSucesso() {

        // Arrange
        autenticarUsuario("ADMIN");

        Produto produto = criarProduto(
                1L,
                "Caderno",
                20,
                true
        );

        LocalDateTime dataHora =
                LocalDateTime.of(2026, 12, 12, 10, 0);

        MovimentacaoEstoque movimentacao =
                MovimentacaoEstoque.builder()
                        .id(1L)
                        .produto(produto)
                        .tipoMovimentacao(TipoMovimentacao.ENTRADA)
                        .quantidade(20)
                        .dataHora(dataHora)
                        .observacao("Estoque inicial.")
                        .build();

        when(movimentacaoEstoqueRepository.findById(1L))
                .thenReturn(Optional.of(movimentacao));

        // Act
        MovimentacaoResponseDto resultado =
                movimentacaoEstoqueService
                        .buscarMovimentacaoPorId(1L);

        // Assert
        assertNotNull(resultado);

        assertEquals(1L, resultado.id());

        assertEquals(1L, resultado.produtoId());

        assertEquals("Caderno", resultado.produtoNome());

        assertEquals(
                TipoMovimentacao.ENTRADA,
                resultado.tipoMovimentacao()
        );

        assertEquals(20, resultado.quantidade());

        assertEquals(dataHora, resultado.dataHora());

        assertEquals(
                "Estoque inicial.",
                resultado.observacao()
        );

        verify(movimentacaoEstoqueRepository, times(1))
                .findById(1L);

        verifyNoInteractions(produtoRepository);

        verifyNoMoreInteractions(movimentacaoEstoqueRepository);
    }
    @Test
    void deveLancarExcecaoAoBuscarMovimentacaoInexistente() {

        // Arrange
        autenticarUsuario("ADMIN");

        when(movimentacaoEstoqueRepository.findById(999L))
                .thenReturn(Optional.empty());

        // Act e Assert
        MovimentacaoNotFoundException exception = assertThrows(
                MovimentacaoNotFoundException.class,
                () -> movimentacaoEstoqueService
                        .buscarMovimentacaoPorId(999L)
        );

        assertEquals(
                "Movimentação com o id: 999 não encontrada.",
                exception.getMessage()
        );

        verify(movimentacaoEstoqueRepository, times(1))
                .findById(999L);

        verifyNoInteractions(produtoRepository);

        verifyNoMoreInteractions(movimentacaoEstoqueRepository);
    }

    @Test
    void deveListarMovimentacoesPorProdutoComSucesso() {

        // Arrange
        autenticarUsuario("ADMIN");

        Produto produto = criarProduto(
                1L,
                "Caderno",
                15,
                true
        );

        LocalDateTime dataHora =
                LocalDateTime.of(2026, 12, 12, 10, 0);

        MovimentacaoEstoque entrada =
                MovimentacaoEstoque.builder()
                        .id(1L)
                        .produto(produto)
                        .tipoMovimentacao(TipoMovimentacao.ENTRADA)
                        .quantidade(20)
                        .dataHora(dataHora)
                        .observacao("Estoque inicial.")
                        .build();

        MovimentacaoEstoque saida =
                MovimentacaoEstoque.builder()
                        .id(2L)
                        .produto(produto)
                        .tipoMovimentacao(TipoMovimentacao.SAIDA)
                        .quantidade(5)
                        .dataHora(dataHora.plusHours(1))
                        .observacao("Retirada de estoque.")
                        .build();

        when(produtoRepository.existsById(1L))
                .thenReturn(true);

        when(movimentacaoEstoqueRepository
                .findByProdutoIdOrderByDataHoraDesc(1L))
                .thenReturn(List.of(saida, entrada));

        // Act
        List<MovimentacaoResponseDto> resultado =
                movimentacaoEstoqueService
                        .listarMovimentacoesPorProduto(1L);

        // Assert
        assertNotNull(resultado);

        assertEquals(2, resultado.size());

        MovimentacaoResponseDto primeira = resultado.get(0);

        assertEquals(2L, primeira.id());
        assertEquals(1L, primeira.produtoId());
        assertEquals("Caderno", primeira.produtoNome());
        assertEquals(TipoMovimentacao.SAIDA,
                primeira.tipoMovimentacao());
        assertEquals(5, primeira.quantidade());
        assertEquals(dataHora.plusHours(1), primeira.dataHora());
        assertEquals("Retirada de estoque.", primeira.observacao());

        MovimentacaoResponseDto segunda = resultado.get(1);

        assertEquals(1L, segunda.id());
        assertEquals(1L, segunda.produtoId());
        assertEquals("Caderno", segunda.produtoNome());
        assertEquals(TipoMovimentacao.ENTRADA,
                segunda.tipoMovimentacao());
        assertEquals(20, segunda.quantidade());
        assertEquals(dataHora, segunda.dataHora());
        assertEquals("Estoque inicial.", segunda.observacao());

        verify(produtoRepository, times(1))
                .existsById(1L);

        verify(movimentacaoEstoqueRepository, times(1))
                .findByProdutoIdOrderByDataHoraDesc(1L);

        verifyNoMoreInteractions(
                produtoRepository,
                movimentacaoEstoqueRepository
        );
    }

    @Test
    void deveRetornarListaVaziaQuandoProdutoNaoPossuirMovimentacoes() {

        // Arrange
        autenticarUsuario("ADMIN");

        when(produtoRepository.existsById(1L))
                .thenReturn(true);

        when(movimentacaoEstoqueRepository
                .findByProdutoIdOrderByDataHoraDesc(1L))
                .thenReturn(List.of());

        // Act
        List<MovimentacaoResponseDto> resultado =
                movimentacaoEstoqueService
                        .listarMovimentacoesPorProduto(1L);

        // Assert
        assertNotNull(resultado);

        assertTrue(resultado.isEmpty());

        verify(produtoRepository, times(1))
                .existsById(1L);

        verify(movimentacaoEstoqueRepository, times(1))
                .findByProdutoIdOrderByDataHoraDesc(1L);

        verifyNoMoreInteractions(
                produtoRepository,
                movimentacaoEstoqueRepository
        );
    }

    @Test
    void deveImpedirConsultaDeMovimentacoesDeProdutoInexistente() {

        // Arrange
        autenticarUsuario("ADMIN");

        when(produtoRepository.existsById(999L))
                .thenReturn(false);

        // Act e Assert
        ProdutoNotFoundException exception = assertThrows(
                ProdutoNotFoundException.class,
                () -> movimentacaoEstoqueService
                        .listarMovimentacoesPorProduto(999L)
        );

        assertEquals(
                "Produto com o id: 999 não encontrado.",
                exception.getMessage()
        );

        verify(produtoRepository, times(1))
                .existsById(999L);

        verifyNoInteractions(movimentacaoEstoqueRepository);

        verifyNoMoreInteractions(produtoRepository);
    }

    @Test
    void deveListarMovimentacoesPorPeriodoComSucesso() {

        // Arrange
        autenticarUsuario("ADMIN");

        LocalDateTime dataInicial =
                LocalDateTime.of(2026, 12, 1, 0, 0);

        LocalDateTime dataFinal =
                LocalDateTime.of(2026, 12, 12, 23, 59);

        LocalDateTime dataEntrada =
                LocalDateTime.of(2026, 12, 5, 10, 0);

        LocalDateTime dataSaida =
                LocalDateTime.of(2026, 12, 10, 14, 0);

        Produto produto = criarProduto(
                1L, "Caderno", 15, true
        );

        MovimentacaoEstoque entrada =
                MovimentacaoEstoque.builder()
                        .id(1L)
                        .produto(produto)
                        .tipoMovimentacao(TipoMovimentacao.ENTRADA)
                        .quantidade(20)
                        .dataHora(dataEntrada)
                        .observacao("Estoque inicial.")
                        .build();

        MovimentacaoEstoque saida =
                MovimentacaoEstoque.builder()
                        .id(2L)
                        .produto(produto)
                        .tipoMovimentacao(TipoMovimentacao.SAIDA)
                        .quantidade(5)
                        .dataHora(dataSaida)
                        .observacao("Retirada de estoque.")
                        .build();

        when(movimentacaoEstoqueRepository
                .findByDataHoraBetweenOrderByDataHoraDesc(
                        dataInicial, dataFinal
                ))
                .thenReturn(List.of(saida, entrada));

        // Act
        List<MovimentacaoResponseDto> resultado =
                movimentacaoEstoqueService
                        .listarMovimentacoesPorPeriodo(
                                dataInicial, dataFinal
                        );

        // Assert
        assertNotNull(resultado);

        assertEquals(2, resultado.size());

        MovimentacaoResponseDto primeira = resultado.get(0);

        assertEquals(2L, primeira.id());
        assertEquals(1L, primeira.produtoId());
        assertEquals("Caderno", primeira.produtoNome());
        assertEquals(TipoMovimentacao.SAIDA,
                primeira.tipoMovimentacao());
        assertEquals(5, primeira.quantidade());
        assertEquals(dataSaida, primeira.dataHora());
        assertEquals("Retirada de estoque.", primeira.observacao());

        MovimentacaoResponseDto segunda = resultado.get(1);

        assertEquals(1L, segunda.id());
        assertEquals(1L, segunda.produtoId());
        assertEquals("Caderno", segunda.produtoNome());
        assertEquals(TipoMovimentacao.ENTRADA,
                segunda.tipoMovimentacao());
        assertEquals(20, segunda.quantidade());
        assertEquals(dataEntrada, segunda.dataHora());
        assertEquals("Estoque inicial.", segunda.observacao());

        verify(movimentacaoEstoqueRepository, times(1))
                .findByDataHoraBetweenOrderByDataHoraDesc(
                        dataInicial, dataFinal
                );

        verifyNoInteractions(produtoRepository);

        verifyNoMoreInteractions(movimentacaoEstoqueRepository);
    }

    @Test
    void deveRetornarListaVaziaQuandoNaoExistiremMovimentacoesNoPeriodo() {

        // Arrange
        autenticarUsuario("ADMIN");

        LocalDateTime dataInicial =
                LocalDateTime.of(2026, 12, 1, 0, 0);

        LocalDateTime dataFinal =
                LocalDateTime.of(2026, 12, 12, 23, 59);

        when(movimentacaoEstoqueRepository
                .findByDataHoraBetweenOrderByDataHoraDesc(
                        dataInicial, dataFinal
                ))
                .thenReturn(List.of());

        // Act
        List<MovimentacaoResponseDto> resultado =
                movimentacaoEstoqueService
                        .listarMovimentacoesPorPeriodo(
                                dataInicial, dataFinal
                        );

        // Assert
        assertNotNull(resultado);

        assertTrue(resultado.isEmpty());

        verify(movimentacaoEstoqueRepository, times(1))
                .findByDataHoraBetweenOrderByDataHoraDesc(
                        dataInicial, dataFinal
                );

        verifyNoInteractions(produtoRepository);

        verifyNoMoreInteractions(movimentacaoEstoqueRepository);
    }

    @Test
    void deveImpedirConsultaComDataInicialNula() {

        // Arrange
        autenticarUsuario("ADMIN");

        LocalDateTime dataFinal =
                LocalDateTime.of(2026, 12, 12, 23, 59);

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> movimentacaoEstoqueService
                        .listarMovimentacoesPorPeriodo(
                                null, dataFinal
                        )
        );

        assertEquals(
                "As datas inicial e final são obrigatórias.",
                exception.getMessage()
        );

        verifyNoInteractions(
                produtoRepository,
                movimentacaoEstoqueRepository
        );
    }

    @Test
    void deveImpedirConsultaComDataFinalNula() {

        // Arrange
        autenticarUsuario("ADMIN");

        LocalDateTime dataInicial =
                LocalDateTime.of(2026, 12, 1, 0, 0);

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> movimentacaoEstoqueService
                        .listarMovimentacoesPorPeriodo(
                                dataInicial, null
                        )
        );

        assertEquals(
                "As datas inicial e final são obrigatórias.",
                exception.getMessage()
        );

        verifyNoInteractions(
                produtoRepository,
                movimentacaoEstoqueRepository
        );
    }

    @Test
    void deveImpedirConsultaComPeriodoInvertido() {

        // Arrange
        autenticarUsuario("ADMIN");

        LocalDateTime dataInicial =
                LocalDateTime.of(2026, 12, 12, 10, 0);

        LocalDateTime dataFinal =
                LocalDateTime.of(2026, 12, 1, 10, 0);

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> movimentacaoEstoqueService
                        .listarMovimentacoesPorPeriodo(
                                dataInicial, dataFinal
                        )
        );

        assertEquals(
                "A data inicial não pode ser posterior à data final.",
                exception.getMessage()
        );

        verifyNoInteractions(
                produtoRepository,
                movimentacaoEstoqueRepository
        );
    }
}