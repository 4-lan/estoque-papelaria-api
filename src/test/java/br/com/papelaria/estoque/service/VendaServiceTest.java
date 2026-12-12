package br.com.papelaria.estoque.service;

import br.com.papelaria.estoque.config.UsuarioDetails;
import br.com.papelaria.estoque.dto.request.*;
import br.com.papelaria.estoque.dto.response.VendaResponseDto;
import br.com.papelaria.estoque.entity.*;
import br.com.papelaria.estoque.entity.enums.*;
import br.com.papelaria.estoque.exception.*;
import br.com.papelaria.estoque.repository.ProdutoRepository;
import br.com.papelaria.estoque.repository.UsuarioRepository;
import br.com.papelaria.estoque.repository.VendaRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VendaServiceTest {

    @Mock
    private VendaRepository vendaRepository;

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private MovimentacaoEstoqueService movimentacaoEstoqueService;

    @InjectMocks
    private VendaService vendaService;

    @AfterEach
    void limparContextoSeguranca() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void deveLancarExcecaoQuandoUsuarioNaoEstiverAutenticado() {

        // Arrange
        SecurityContextHolder.clearContext();

        VendaRequestDto request = new VendaRequestDto(
                List.of(new ItemVendaRequestDto(1L, 2)),
                List.of(new PagamentoVendaRequestDto(
                        FormaPagamento.PIX,
                        new BigDecimal("30.00")
                )),
                BigDecimal.ZERO
        );

        // Act e Assert
        AuthenticationCredentialsNotFoundException exception =
                assertThrows(
                        AuthenticationCredentialsNotFoundException.class,
                        () -> vendaService.registrarVenda(request)
                );

        assertEquals(
                "Usuário não autenticado.",
                exception.getMessage()
        );

        verifyNoInteractions(
                vendaRepository,
                produtoRepository,
                usuarioRepository,
                movimentacaoEstoqueService
        );
    }

    private Usuario autenticarUsuario(PerfilUsuario perfil) {

        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setNome("Usuário Teste");
        usuario.setPerfil(perfil);
        usuario.setAtivo(true);

        UsuarioDetails usuarioDetails = mock(UsuarioDetails.class);

        when(usuarioDetails.getId()).thenReturn(1L);

        Authentication authentication = mock(Authentication.class);

        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(usuarioDetails);

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(usuario));

        return usuario;
    }

    private Produto criarProduto(
            Long id,
            String nome,
            String precoVenda,
            String precoCusto,
            Integer estoque,
            boolean ativo) {

        Produto produto = new Produto();

        produto.setId(id);
        produto.setNome(nome);
        produto.setPrecoVenda(new BigDecimal(precoVenda));
        produto.setPrecoCusto(new BigDecimal(precoCusto));
        produto.setQuantidadeEstoque(estoque);
        produto.setAtivo(ativo);

        return produto;
    }

    @Test
    void deveRegistrarVendaComSucesso() {

        // Arrange
        Usuario usuario = autenticarUsuario(PerfilUsuario.ADMIN);

        Produto produto = criarProduto(
                1L,
                "Caneta Azul",
                "5.00",
                "2.00",
                20,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        VendaRequestDto request = new VendaRequestDto(
                List.of(new ItemVendaRequestDto(1L, 3)),
                List.of(new PagamentoVendaRequestDto(
                        FormaPagamento.PIX,
                        new BigDecimal("15.00")
                )),
                BigDecimal.ZERO
        );

        when(vendaRepository.save(any(Venda.class)))
                .thenAnswer(invocation -> {
                    Venda venda = invocation.getArgument(0);
                    venda.setId(1L);
                    return venda;
                });

        // Act
        VendaResponseDto resultado =
                vendaService.registrarVenda(request);

        // Assert
        assertEquals(1L, resultado.id());
        assertEquals(usuario.getId(), resultado.usuarioId());
        assertEquals(StatusVenda.CONCLUIDA, resultado.status());

        assertEquals(
                new BigDecimal("15.00"),
                resultado.valorSubtotal()
        );

        assertEquals(
                new BigDecimal("15.00"),
                resultado.valorTotal()
        );

        assertEquals(
                new BigDecimal("15.00"),
                resultado.valorRecebido()
        );

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(resultado.desconto())
        );

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(resultado.troco())
        );

        assertEquals(1, resultado.itens().size());
        assertEquals(3, resultado.itens().get(0).quantidade());

        assertEquals(1, resultado.pagamentos().size());

        assertEquals(
                FormaPagamento.PIX,
                resultado.pagamentos().get(0).formaPagamento()
        );

        // Verificar a venda enviada ao repository
        ArgumentCaptor<Venda> vendaCaptor =
                ArgumentCaptor.forClass(Venda.class);

        verify(vendaRepository).save(vendaCaptor.capture());

        Venda vendaSalva = vendaCaptor.getValue();

        assertEquals(
                new BigDecimal("2.00"),
                vendaSalva.getItens().get(0).getPrecoCustoUnitario()
        );

        // Verificar a solicitação de baixa do estoque
        ArgumentCaptor<MovimentacaoRequestDto> movimentacaoCaptor =
                ArgumentCaptor.forClass(MovimentacaoRequestDto.class);

        verify(movimentacaoEstoqueService)
                .registrarMovimentacao(movimentacaoCaptor.capture());

        MovimentacaoRequestDto movimentacao =
                movimentacaoCaptor.getValue();

        assertEquals(1L, movimentacao.produtoId());
        assertEquals(3, movimentacao.quantidade());

        assertEquals(
                TipoMovimentacao.SAIDA,
                movimentacao.tipoMovimentacao()
        );

        assertEquals(
                "Saída referente à venda #1",
                movimentacao.observacao()
        );

        verify(produtoRepository).findByIdForUpdate(1L);
        verify(usuarioRepository).findById(1L);
    }

    @Test
    void deveAgruparProdutosRepetidosNaMesmaVenda() {

        // Arrange
        autenticarUsuario(PerfilUsuario.ADMIN);

        Produto produto = criarProduto(
                1L,
                "Caderno",
                "15.00",
                "8.00",
                20,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        VendaRequestDto request = new VendaRequestDto(
                List.of(
                        new ItemVendaRequestDto(1L, 2),
                        new ItemVendaRequestDto(1L, 3)
                ),
                List.of(
                        new PagamentoVendaRequestDto(
                                FormaPagamento.PIX,
                                new BigDecimal("75.00")
                        )
                ),
                BigDecimal.ZERO
        );

        when(vendaRepository.save(any(Venda.class)))
                .thenAnswer(invocation -> {
                    Venda venda = invocation.getArgument(0);
                    venda.setId(1L);
                    return venda;
                });

        // Act
        VendaResponseDto resultado =
                vendaService.registrarVenda(request);

        // Assert
        assertNotNull(resultado);

        assertEquals(1L, resultado.id());

        assertEquals(
                StatusVenda.CONCLUIDA,
                resultado.status()
        );

        assertEquals(1, resultado.itens().size());

        assertEquals(
                1L,
                resultado.itens().get(0).produtoId()
        );

        assertEquals(
                5,
                resultado.itens().get(0).quantidade()
        );

        assertEquals(
                new BigDecimal("75.00"),
                resultado.valorSubtotal()
        );

        assertEquals(
                new BigDecimal("75.00"),
                resultado.valorTotal()
        );

        assertEquals(
                new BigDecimal("75.00"),
                resultado.valorRecebido()
        );

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(resultado.troco())
        );

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verify(vendaRepository, times(1))
                .save(any(Venda.class));

        verify(movimentacaoEstoqueService, times(1))
                .registrarMovimentacao(
                        argThat(movimentacao ->
                                movimentacao.produtoId().equals(1L)
                                        && movimentacao.quantidade().equals(5)
                                        && movimentacao.tipoMovimentacao()
                                        == TipoMovimentacao.SAIDA
                        )
                );

        verifyNoMoreInteractions(movimentacaoEstoqueService);
    }

    @Test
    void deveLancarExcecaoQuandoEstoqueForInsuficiente() {

        // Arrange
        autenticarUsuario(PerfilUsuario.ADMIN);

        Produto produto = criarProduto(
                1L,
                "Caderno",
                "15.00",
                "8.00",
                5,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        VendaRequestDto request = new VendaRequestDto(
                List.of(
                        new ItemVendaRequestDto(1L, 8)
                ),
                List.of(
                        new PagamentoVendaRequestDto(
                                FormaPagamento.PIX,
                                new BigDecimal("120.00")
                        )
                ),
                BigDecimal.ZERO
        );

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.registrarVenda(request)
        );

        assertEquals(
                "Estoque insuficiente para o produto: Caderno. "
                        + "Quantidade disponível: 5. "
                        + "Quantidade solicitada: 8",
                exception.getMessage()
        );

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verifyNoInteractions(
                vendaRepository,
                movimentacaoEstoqueService
        );
    }
    @Test
    void deveLancarExcecaoQuandoProdutoEstiverInativo() {

        // Arrange
        autenticarUsuario(PerfilUsuario.ADMIN);

        Produto produto = criarProduto(
                1L,
                "Caderno",
                "15.00",
                "8.00",
                20,
                false
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        VendaRequestDto request = new VendaRequestDto(
                List.of(
                        new ItemVendaRequestDto(1L, 3)
                ),
                List.of(
                        new PagamentoVendaRequestDto(
                                FormaPagamento.PIX,
                                new BigDecimal("45.00")
                        )
                ),
                BigDecimal.ZERO
        );

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.registrarVenda(request)
        );

        assertTrue(exception.getMessage().contains("inativo"));

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verifyNoInteractions(
                vendaRepository,
                movimentacaoEstoqueService
        );

        assertEquals(20, produto.getQuantidadeEstoque());
    }

    @Test
    void deveLancarExcecaoQuandoProdutoNaoExistir() {

        // Arrange
        autenticarUsuario(PerfilUsuario.ADMIN);

        when(produtoRepository.findByIdForUpdate(999L))
                .thenReturn(Optional.empty());

        VendaRequestDto request = new VendaRequestDto(
                List.of(
                        new ItemVendaRequestDto(999L, 2)
                ),
                List.of(
                        new PagamentoVendaRequestDto(
                                FormaPagamento.PIX,
                                new BigDecimal("30.00")
                        )
                ),
                BigDecimal.ZERO
        );

        // Act e Assert
        ProdutoNotFoundException exception = assertThrows(
                ProdutoNotFoundException.class,
                () -> vendaService.registrarVenda(request)
        );

        assertTrue(exception.getMessage().contains("999"));

        verify(produtoRepository, times(1))
                .findByIdForUpdate(999L);

        verifyNoInteractions(
                vendaRepository,
                movimentacaoEstoqueService
        );
    }

    @Test
    void deveLancarExcecaoQuandoPagamentoForInsuficiente() {

        // Arrange
        autenticarUsuario(PerfilUsuario.ADMIN);

        Produto produto = criarProduto(
                1L,
                "Caderno",
                "15.00",
                "8.00",
                20,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        VendaRequestDto request = new VendaRequestDto(
                List.of(
                        new ItemVendaRequestDto(1L, 3)
                ),
                List.of(
                        new PagamentoVendaRequestDto(
                                FormaPagamento.PIX,
                                new BigDecimal("30.00")
                        )
                ),
                BigDecimal.ZERO
        );

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.registrarVenda(request)
        );

        assertNotNull(exception.getMessage());

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verifyNoInteractions(
                vendaRepository,
                movimentacaoEstoqueService
        );

        assertEquals(20, produto.getQuantidadeEstoque());
    }

    @Test
    void deveLancarExcecaoQuandoPagamentoPixForSuperiorAoTotal() {

        // Arrange
        autenticarUsuario(PerfilUsuario.ADMIN);

        Produto produto = criarProduto(
                1L,
                "Caderno",
                "15.00",
                "8.00",
                20,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        VendaRequestDto request = new VendaRequestDto(
                List.of(
                        new ItemVendaRequestDto(1L, 3)
                ),
                List.of(
                        new PagamentoVendaRequestDto(
                                FormaPagamento.PIX,
                                new BigDecimal("50.00")
                        )
                ),
                BigDecimal.ZERO
        );

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.registrarVenda(request)
        );

        assertNotNull(exception.getMessage());

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verifyNoInteractions(
                vendaRepository,
                movimentacaoEstoqueService
        );

        assertEquals(20, produto.getQuantidadeEstoque());
    }

    @Test
    void deveRegistrarVendaEmDinheiroComTroco() {

        // Arrange
        autenticarUsuario(PerfilUsuario.ADMIN);

        Produto produto = criarProduto(
                1L,
                "Caderno",
                "15.00",
                "8.00",
                20,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        VendaRequestDto request = new VendaRequestDto(
                List.of(
                        new ItemVendaRequestDto(1L, 3)
                ),
                List.of(
                        new PagamentoVendaRequestDto(
                                FormaPagamento.DINHEIRO,
                                new BigDecimal("50.00")
                        )
                ),
                BigDecimal.ZERO
        );

        when(vendaRepository.save(any(Venda.class)))
                .thenAnswer(invocation -> {
                    Venda venda = invocation.getArgument(0);
                    venda.setId(1L);
                    return venda;
                });

        // Act
        VendaResponseDto resultado =
                vendaService.registrarVenda(request);

        // Assert
        assertEquals(
                StatusVenda.CONCLUIDA,
                resultado.status()
        );

        assertEquals(
                new BigDecimal("45.00"),
                resultado.valorSubtotal()
        );

        assertEquals(
                new BigDecimal("45.00"),
                resultado.valorTotal()
        );

        assertEquals(
                new BigDecimal("50.00"),
                resultado.valorRecebido()
        );

        assertEquals(
                new BigDecimal("5.00"),
                resultado.troco()
        );

        assertEquals(1, resultado.pagamentos().size());

        assertEquals(
                FormaPagamento.DINHEIRO,
                resultado.pagamentos().get(0).formaPagamento()
        );

        assertEquals(
                new BigDecimal("50.00"),
                resultado.pagamentos().get(0).valor()
        );

        ArgumentCaptor<Venda> vendaCaptor =
                ArgumentCaptor.forClass(Venda.class);

        verify(vendaRepository).save(vendaCaptor.capture());

        Venda vendaSalva = vendaCaptor.getValue();

        assertEquals(
                new BigDecimal("5.00"),
                vendaSalva.getTroco()
        );

        verify(movimentacaoEstoqueService)
                .registrarMovimentacao(
                        argThat(movimentacao ->
                                movimentacao.produtoId().equals(1L)
                                        && movimentacao.quantidade().equals(3)
                                        && movimentacao.tipoMovimentacao()
                                        == TipoMovimentacao.SAIDA
                        )
                );

        verifyNoMoreInteractions(movimentacaoEstoqueService);
    }

    @Test
    void deveRegistrarVendaComPagamentoMistoETroco() {

        // Arrange
        autenticarUsuario(PerfilUsuario.ADMIN);

        Produto produto = criarProduto(
                1L,
                "Caderno",
                "15.00",
                "8.00",
                20,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        VendaRequestDto request = new VendaRequestDto(
                List.of(
                        new ItemVendaRequestDto(1L, 3)
                ),
                List.of(
                        new PagamentoVendaRequestDto(
                                FormaPagamento.PIX,
                                new BigDecimal("20.00")
                        ),
                        new PagamentoVendaRequestDto(
                                FormaPagamento.DINHEIRO,
                                new BigDecimal("30.00")
                        )
                ),
                BigDecimal.ZERO
        );

        when(vendaRepository.save(any(Venda.class)))
                .thenAnswer(invocation -> {
                    Venda venda = invocation.getArgument(0);
                    venda.setId(1L);
                    return venda;
                });

        // Act
        VendaResponseDto resultado =
                vendaService.registrarVenda(request);

        // Assert
        assertEquals(
                StatusVenda.CONCLUIDA,
                resultado.status()
        );

        assertEquals(
                new BigDecimal("45.00"),
                resultado.valorTotal()
        );

        assertEquals(
                new BigDecimal("50.00"),
                resultado.valorRecebido()
        );

        assertEquals(
                new BigDecimal("5.00"),
                resultado.troco()
        );

        assertEquals(2, resultado.pagamentos().size());

        assertTrue(
                resultado.pagamentos().stream()
                        .anyMatch(pagamento ->
                                pagamento.formaPagamento()
                                        == FormaPagamento.PIX
                                        && pagamento.valor().compareTo(
                                        new BigDecimal("20.00")
                                ) == 0
                        )
        );

        assertTrue(
                resultado.pagamentos().stream()
                        .anyMatch(pagamento ->
                                pagamento.formaPagamento()
                                        == FormaPagamento.DINHEIRO
                                        && pagamento.valor().compareTo(
                                        new BigDecimal("30.00")
                                ) == 0
                        )
        );

        ArgumentCaptor<Venda> vendaCaptor =
                ArgumentCaptor.forClass(Venda.class);

        verify(vendaRepository).save(vendaCaptor.capture());

        Venda vendaSalva = vendaCaptor.getValue();

        assertEquals(
                new BigDecimal("5.00"),
                vendaSalva.getTroco()
        );

        assertEquals(2, vendaSalva.getPagamentos().size());

        verify(movimentacaoEstoqueService)
                .registrarMovimentacao(
                        argThat(movimentacao ->
                                movimentacao.produtoId().equals(1L)
                                        && movimentacao.quantidade().equals(3)
                                        && movimentacao.tipoMovimentacao()
                                        == TipoMovimentacao.SAIDA
                        )
                );

        verifyNoMoreInteractions(movimentacaoEstoqueService);
    }

    @Test
    void deveLancarExcecaoQuandoTrocoForSuperiorAoDinheiroRecebido() {

        // Arrange
        autenticarUsuario(PerfilUsuario.ADMIN);

        Produto produto = criarProduto(
                1L,
                "Caderno",
                "15.00",
                "8.00",
                20,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        VendaRequestDto request = new VendaRequestDto(
                List.of(
                        new ItemVendaRequestDto(1L, 3)
                ),
                List.of(
                        new PagamentoVendaRequestDto(
                                FormaPagamento.PIX,
                                new BigDecimal("50.00")
                        ),
                        new PagamentoVendaRequestDto(
                                FormaPagamento.DINHEIRO,
                                new BigDecimal("10.00")
                        )
                ),
                BigDecimal.ZERO
        );

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.registrarVenda(request)
        );

        assertNotNull(exception.getMessage());

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verifyNoInteractions(
                vendaRepository,
                movimentacaoEstoqueService
        );

        assertEquals(20, produto.getQuantidadeEstoque());
    }

    @Test
    void deveRegistrarVendaComDescontoConcedidoPeloAdmin() {

        // Arrange
        autenticarUsuario(PerfilUsuario.ADMIN);

        Produto produto = criarProduto(
                1L,
                "Caderno",
                "15.00",
                "8.00",
                20,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        VendaRequestDto request = new VendaRequestDto(
                List.of(
                        new ItemVendaRequestDto(1L, 3)
                ),
                List.of(
                        new PagamentoVendaRequestDto(
                                FormaPagamento.PIX,
                                new BigDecimal("40.00")
                        )
                ),
                new BigDecimal("5.00")
        );

        when(vendaRepository.save(any(Venda.class)))
                .thenAnswer(invocation -> {
                    Venda venda = invocation.getArgument(0);
                    venda.setId(1L);
                    return venda;
                });

        // Act
        VendaResponseDto resultado =
                vendaService.registrarVenda(request);

        // Assert
        assertEquals(
                StatusVenda.CONCLUIDA,
                resultado.status()
        );

        assertEquals(
                new BigDecimal("45.00"),
                resultado.valorSubtotal()
        );

        assertEquals(
                new BigDecimal("5.00"),
                resultado.desconto()
        );

        assertEquals(
                new BigDecimal("40.00"),
                resultado.valorTotal()
        );

        assertEquals(
                new BigDecimal("40.00"),
                resultado.valorRecebido()
        );

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(resultado.troco())
        );

        ArgumentCaptor<Venda> vendaCaptor =
                ArgumentCaptor.forClass(Venda.class);

        verify(vendaRepository).save(vendaCaptor.capture());

        Venda vendaSalva = vendaCaptor.getValue();

        assertEquals(
                new BigDecimal("5.00"),
                vendaSalva.getDesconto()
        );

        assertEquals(
                new BigDecimal("40.00"),
                vendaSalva.getValorTotal()
        );

        verify(movimentacaoEstoqueService)
                .registrarMovimentacao(
                        argThat(movimentacao ->
                                movimentacao.produtoId().equals(1L)
                                        && movimentacao.quantidade().equals(3)
                                        && movimentacao.tipoMovimentacao()
                                        == TipoMovimentacao.SAIDA
                        )
                );

        verifyNoMoreInteractions(movimentacaoEstoqueService);
    }

    @Test
    void deveImpedirFuncionarioDeConcederDesconto() {

        // Arrange
        autenticarUsuario(PerfilUsuario.FUNCIONARIO);

        Produto produto = criarProduto(
                1L,
                "Caderno",
                "15.00",
                "8.00",
                20,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        VendaRequestDto request = new VendaRequestDto(
                List.of(
                        new ItemVendaRequestDto(1L, 3)
                ),
                List.of(
                        new PagamentoVendaRequestDto(
                                FormaPagamento.PIX,
                                new BigDecimal("40.00")
                        )
                ),
                new BigDecimal("5.00")
        );

        // Act e Assert
        AccessDeniedException exception = assertThrows(
                AccessDeniedException.class,
                () -> vendaService.registrarVenda(request)
        );

        assertNotNull(exception.getMessage());

        verifyNoInteractions(
                vendaRepository,
                movimentacaoEstoqueService
        );

        assertEquals(20, produto.getQuantidadeEstoque());
    }

    @Test
    void deveLancarExcecaoQuandoDescontoForIgualAoSubtotal() {

        // Arrange
        autenticarUsuario(PerfilUsuario.ADMIN);

        Produto produto = criarProduto(
                1L,
                "Caderno",
                "15.00",
                "8.00",
                20,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        VendaRequestDto request = new VendaRequestDto(
                List.of(
                        new ItemVendaRequestDto(1L, 3)
                ),
                List.of(
                        new PagamentoVendaRequestDto(
                                FormaPagamento.PIX,
                                new BigDecimal("45.00")
                        )
                ),
                new BigDecimal("45.00")
        );

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.registrarVenda(request)
        );

        assertTrue(
                exception.getMessage()
                        .toLowerCase()
                        .contains("desconto")
        );

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verifyNoInteractions(
                vendaRepository,
                movimentacaoEstoqueService
        );

        assertEquals(20, produto.getQuantidadeEstoque());
    }

    @Test
    void deveLancarExcecaoQuandoDescontoForSuperiorAoSubtotal() {

        // Arrange
        autenticarUsuario(PerfilUsuario.ADMIN);

        Produto produto = criarProduto(
                1L,
                "Caderno",
                "15.00",
                "8.00",
                20,
                true
        );

        when(produtoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(produto));

        VendaRequestDto request = new VendaRequestDto(
                List.of(
                        new ItemVendaRequestDto(1L, 3)
                ),
                List.of(
                        new PagamentoVendaRequestDto(
                                FormaPagamento.PIX,
                                new BigDecimal("45.00")
                        )
                ),
                new BigDecimal("50.00")
        );

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.registrarVenda(request)
        );

        assertTrue(
                exception.getMessage()
                        .toLowerCase()
                        .contains("desconto")
        );

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verifyNoInteractions(
                vendaRepository,
                movimentacaoEstoqueService
        );

        assertEquals(20, produto.getQuantidadeEstoque());
    }
}