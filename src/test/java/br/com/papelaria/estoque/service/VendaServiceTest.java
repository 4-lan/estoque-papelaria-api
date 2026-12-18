package br.com.papelaria.estoque.service;

import br.com.papelaria.estoque.config.UsuarioDetails;
import br.com.papelaria.estoque.dto.request.*;
import br.com.papelaria.estoque.dto.response.VendaResponseDto;
import br.com.papelaria.estoque.dto.response.VendaRegistroResultadoDto;
import br.com.papelaria.estoque.entity.*;
import br.com.papelaria.estoque.entity.enums.*;
import br.com.papelaria.estoque.exception.*;
import br.com.papelaria.estoque.repository.ProdutoRepository;
import br.com.papelaria.estoque.repository.UsuarioRepository;
import br.com.papelaria.estoque.repository.VendaRepository;
import br.com.papelaria.estoque.repository.VendaIdempotenciaRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VendaServiceTest {

    private static final String CHAVE_IDEMPOTENCIA =
            "550e8400-e29b-41d4-a716-446655440000";

    private static final UUID CHAVE_IDEMPOTENCIA_UUID =
            UUID.fromString(CHAVE_IDEMPOTENCIA);

    @Mock
    private VendaIdempotenciaRepository vendaIdempotenciaRepository;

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
                        () -> vendaService.registrarVenda(request, CHAVE_IDEMPOTENCIA)
                );

        assertEquals(
                "Usuário não autenticado.",
                exception.getMessage()
        );

        verifyNoInteractions(
                vendaIdempotenciaRepository,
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

    private Venda criarVendaParaConsulta(
            Long vendaId,
            Long usuarioId,
            LocalDateTime dataHora,
            StatusVenda status) {

        Usuario usuario = new Usuario();
        usuario.setId(usuarioId);
        usuario.setNome("Funcionário Teste");
        usuario.setPerfil(PerfilUsuario.FUNCIONARIO);
        usuario.setAtivo(true);

        Produto produto = criarProduto(
                1L,
                "Caderno",
                "15.00",
                "8.00",
                17,
                true
        );

        Venda venda = Venda.builder()
                .id(vendaId)
                .usuario(usuario)
                .dataHora(dataHora)
                .valorSubtotal(new BigDecimal("45.00"))
                .desconto(BigDecimal.ZERO)
                .valorTotal(new BigDecimal("45.00"))
                .valorRecebido(new BigDecimal("45.00"))
                .troco(BigDecimal.ZERO)
                .status(status)
                .build();

        ItemVenda item = ItemVenda.builder()
                .id(1L)
                .venda(venda)
                .produto(produto)
                .quantidade(3)
                .precoUnitario(new BigDecimal("15.00"))
                .precoCustoUnitario(new BigDecimal("8.00"))
                .subtotal(new BigDecimal("45.00"))
                .build();

        PagamentoVenda pagamento = PagamentoVenda.builder()
                .id(1L)
                .venda(venda)
                .formaPagamento(FormaPagamento.PIX)
                .valor(new BigDecimal("45.00"))
                .build();

        venda.setItens(List.of(item));
        venda.setPagamentos(List.of(pagamento));

        if (status == StatusVenda.CANCELADA) {

            Usuario administrador = new Usuario();
            administrador.setId(99L);
            administrador.setNome("Administrador");
            administrador.setPerfil(PerfilUsuario.ADMIN);
            administrador.setAtivo(true);

            venda.setDataHoraCancelamento(dataHora.plusHours(1));
            venda.setMotivoCancelamento("Cliente desistiu da compra.");
            venda.setCanceladoPor(administrador);
        }

        return venda;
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
        VendaRegistroResultadoDto registro =
                vendaService.registrarVenda(request, CHAVE_IDEMPOTENCIA);

        assertTrue(registro.novaVenda());
        verify(vendaIdempotenciaRepository).bloquearChave(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository).findByChaveIdempotencia(CHAVE_IDEMPOTENCIA_UUID);
        VendaResponseDto resultado = registro.venda();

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
        VendaRegistroResultadoDto registro =
                vendaService.registrarVenda(request, CHAVE_IDEMPOTENCIA);

        assertTrue(registro.novaVenda());
        verify(vendaIdempotenciaRepository).bloquearChave(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository).findByChaveIdempotencia(CHAVE_IDEMPOTENCIA_UUID);
        VendaResponseDto resultado = registro.venda();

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
                () -> vendaService.registrarVenda(request, CHAVE_IDEMPOTENCIA)
        );

        assertEquals(
                "Estoque insuficiente para o produto: Caderno. "
                        + "Quantidade disponível: 5. "
                        + "Quantidade solicitada: 8",
                exception.getMessage()
        );

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verify(vendaIdempotenciaRepository)
                .bloquearChave(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository)
                .findByChaveIdempotencia(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository, never()).save(any(Venda.class));
        verifyNoMoreInteractions(vendaRepository);
        verifyNoInteractions(movimentacaoEstoqueService);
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
                () -> vendaService.registrarVenda(request, CHAVE_IDEMPOTENCIA)
        );

        assertTrue(exception.getMessage().contains("inativo"));

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verify(vendaIdempotenciaRepository)
                .bloquearChave(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository)
                .findByChaveIdempotencia(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository, never()).save(any(Venda.class));
        verifyNoMoreInteractions(vendaRepository);
        verifyNoInteractions(movimentacaoEstoqueService);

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
                () -> vendaService.registrarVenda(request, CHAVE_IDEMPOTENCIA)
        );

        assertTrue(exception.getMessage().contains("999"));

        verify(produtoRepository, times(1))
                .findByIdForUpdate(999L);

        verify(vendaIdempotenciaRepository)
                .bloquearChave(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository)
                .findByChaveIdempotencia(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository, never()).save(any(Venda.class));
        verifyNoMoreInteractions(vendaRepository);
        verifyNoInteractions(movimentacaoEstoqueService);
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
                () -> vendaService.registrarVenda(request, CHAVE_IDEMPOTENCIA)
        );

        assertNotNull(exception.getMessage());

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verify(vendaIdempotenciaRepository)
                .bloquearChave(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository)
                .findByChaveIdempotencia(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository, never()).save(any(Venda.class));
        verifyNoMoreInteractions(vendaRepository);
        verifyNoInteractions(movimentacaoEstoqueService);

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
                () -> vendaService.registrarVenda(request, CHAVE_IDEMPOTENCIA)
        );

        assertNotNull(exception.getMessage());

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verify(vendaIdempotenciaRepository)
                .bloquearChave(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository)
                .findByChaveIdempotencia(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository, never()).save(any(Venda.class));
        verifyNoMoreInteractions(vendaRepository);
        verifyNoInteractions(movimentacaoEstoqueService);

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
        VendaRegistroResultadoDto registro =
                vendaService.registrarVenda(request, CHAVE_IDEMPOTENCIA);

        assertTrue(registro.novaVenda());
        verify(vendaIdempotenciaRepository).bloquearChave(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository).findByChaveIdempotencia(CHAVE_IDEMPOTENCIA_UUID);
        VendaResponseDto resultado = registro.venda();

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
        VendaRegistroResultadoDto registro =
                vendaService.registrarVenda(request, CHAVE_IDEMPOTENCIA);

        assertTrue(registro.novaVenda());
        verify(vendaIdempotenciaRepository).bloquearChave(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository).findByChaveIdempotencia(CHAVE_IDEMPOTENCIA_UUID);
        VendaResponseDto resultado = registro.venda();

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
                () -> vendaService.registrarVenda(request, CHAVE_IDEMPOTENCIA)
        );

        assertNotNull(exception.getMessage());

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verify(vendaIdempotenciaRepository)
                .bloquearChave(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository)
                .findByChaveIdempotencia(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository, never()).save(any(Venda.class));
        verifyNoMoreInteractions(vendaRepository);
        verifyNoInteractions(movimentacaoEstoqueService);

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
        VendaRegistroResultadoDto registro =
                vendaService.registrarVenda(request, CHAVE_IDEMPOTENCIA);

        assertTrue(registro.novaVenda());
        verify(vendaIdempotenciaRepository).bloquearChave(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository).findByChaveIdempotencia(CHAVE_IDEMPOTENCIA_UUID);
        VendaResponseDto resultado = registro.venda();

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
                () -> vendaService.registrarVenda(request, CHAVE_IDEMPOTENCIA)
        );

        assertNotNull(exception.getMessage());

        verify(vendaIdempotenciaRepository)
                .bloquearChave(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository)
                .findByChaveIdempotencia(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository, never()).save(any(Venda.class));
        verifyNoMoreInteractions(vendaRepository);
        verifyNoInteractions(movimentacaoEstoqueService);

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
                () -> vendaService.registrarVenda(request, CHAVE_IDEMPOTENCIA)
        );

        assertTrue(
                exception.getMessage()
                        .toLowerCase()
                        .contains("desconto")
        );

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verify(vendaIdempotenciaRepository)
                .bloquearChave(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository)
                .findByChaveIdempotencia(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository, never()).save(any(Venda.class));
        verifyNoMoreInteractions(vendaRepository);
        verifyNoInteractions(movimentacaoEstoqueService);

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
                () -> vendaService.registrarVenda(request, CHAVE_IDEMPOTENCIA)
        );

        assertTrue(
                exception.getMessage()
                        .toLowerCase()
                        .contains("desconto")
        );

        verify(produtoRepository, times(1))
                .findByIdForUpdate(1L);

        verify(vendaIdempotenciaRepository)
                .bloquearChave(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository)
                .findByChaveIdempotencia(CHAVE_IDEMPOTENCIA_UUID);
        verify(vendaRepository, never()).save(any(Venda.class));
        verifyNoMoreInteractions(vendaRepository);
        verifyNoInteractions(movimentacaoEstoqueService);

        assertEquals(20, produto.getQuantidadeEstoque());
    }

    @Test
    void deveCancelarVendaComSucesso() {

        // Arrange
        Usuario admin = autenticarUsuario(PerfilUsuario.ADMIN);

        Produto produto = criarProduto(
                1L,
                "Caderno",
                "15.00",
                "8.00",
                17,
                true
        );

        Venda venda = Venda.builder()
                .id(1L)
                .usuario(admin)
                .dataHora(LocalDateTime.now().minusHours(1))
                .valorSubtotal(new BigDecimal("45.00"))
                .desconto(BigDecimal.ZERO)
                .valorTotal(new BigDecimal("45.00"))
                .valorRecebido(new BigDecimal("45.00"))
                .troco(BigDecimal.ZERO)
                .status(StatusVenda.CONCLUIDA)
                .build();

        ItemVenda item = ItemVenda.builder()
                .id(1L)
                .venda(venda)
                .produto(produto)
                .quantidade(3)
                .precoUnitario(new BigDecimal("15.00"))
                .precoCustoUnitario(new BigDecimal("8.00"))
                .subtotal(new BigDecimal("45.00"))
                .build();

        PagamentoVenda pagamento = PagamentoVenda.builder()
                .id(1L)
                .venda(venda)
                .formaPagamento(FormaPagamento.PIX)
                .valor(new BigDecimal("45.00"))
                .build();

        venda.setItens(List.of(item));
        venda.setPagamentos(List.of(pagamento));

        when(vendaRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(venda));

        when(vendaRepository.save(any(Venda.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CancelamentoVendaRequestDto request =
                new CancelamentoVendaRequestDto(
                        "Cliente desistiu da compra."
                );

        // Act
        VendaResponseDto resultado =
                vendaService.cancelarVenda(1L, request);

        // Assert
        assertNotNull(resultado);

        assertEquals(1L, resultado.id());

        assertEquals(
                StatusVenda.CANCELADA,
                resultado.status()
        );

        assertEquals(
                "Cliente desistiu da compra.",
                resultado.motivoCancelamento()
        );

        assertNotNull(resultado.dataHoraCancelamento());

        assertEquals(
                admin.getId(),
                resultado.canceladoPorId()
        );

        assertEquals(
                new BigDecimal("45.00"),
                resultado.valorTotal()
        );

        verify(vendaRepository, times(1))
                .findByIdForUpdate(1L);

        verify(movimentacaoEstoqueService, times(1))
                .estornarEstoqueVenda(1L, 3, 1L);

        verify(vendaRepository, times(1))
                .save(venda);

        verifyNoMoreInteractions(movimentacaoEstoqueService);

        verifyNoInteractions(produtoRepository);
    }

    @Test
    void deveLancarExcecaoAoCancelarVendaInexistente() {

        // Arrange
        autenticarUsuario(PerfilUsuario.ADMIN);

        when(vendaRepository.findByIdForUpdate(999L))
                .thenReturn(Optional.empty());

        CancelamentoVendaRequestDto request =
                new CancelamentoVendaRequestDto(
                        "Cliente desistiu da compra."
                );

        // Act e Assert
        VendaNotFoundException exception = assertThrows(
                VendaNotFoundException.class,
                () -> vendaService.cancelarVenda(999L, request)
        );

        assertEquals(
                "Venda com o id: 999 não encontrada.",
                exception.getMessage()
        );

        verify(vendaRepository, times(1))
                .findByIdForUpdate(999L);

        verify(vendaRepository, never())
                .save(any(Venda.class));

        verifyNoInteractions(
                produtoRepository,
                movimentacaoEstoqueService
        );
    }

    @Test
    void deveImpedirCancelamentoDeVendaJaCancelada() {

        // Arrange
        Usuario admin = autenticarUsuario(PerfilUsuario.ADMIN);

        LocalDateTime dataCancelamentoOriginal =
                LocalDateTime.now().minusHours(1);

        Venda venda = Venda.builder()
                .id(1L)
                .usuario(admin)
                .status(StatusVenda.CANCELADA)
                .dataHoraCancelamento(dataCancelamentoOriginal)
                .motivoCancelamento("Cliente desistiu da compra.")
                .canceladoPor(admin)
                .build();

        when(vendaRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(venda));

        CancelamentoVendaRequestDto request =
                new CancelamentoVendaRequestDto(
                        "Segundo cancelamento."
                );

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.cancelarVenda(1L, request)
        );

        assertEquals(
                "Somente vendas concluídas podem ser canceladas.",
                exception.getMessage()
        );

        assertEquals(
                StatusVenda.CANCELADA,
                venda.getStatus()
        );

        assertEquals(
                "Cliente desistiu da compra.",
                venda.getMotivoCancelamento()
        );

        assertEquals(
                dataCancelamentoOriginal,
                venda.getDataHoraCancelamento()
        );

        assertSame(admin, venda.getCanceladoPor());

        verify(vendaRepository, times(1))
                .findByIdForUpdate(1L);

        verify(vendaRepository, never())
                .save(any(Venda.class));

        verifyNoInteractions(
                produtoRepository,
                movimentacaoEstoqueService
        );
    }

    @Test
    void deveImpedirCancelamentoSemAutenticacao() {

        // Arrange
        SecurityContextHolder.clearContext();

        CancelamentoVendaRequestDto request =
                new CancelamentoVendaRequestDto(
                        "Cliente desistiu da compra."
                );

        // Act e Assert
        AuthenticationCredentialsNotFoundException exception =
                assertThrows(
                        AuthenticationCredentialsNotFoundException.class,
                        () -> vendaService.cancelarVenda(1L, request)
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

    @Test
    void deveEstornarTodosOsProdutosAoCancelarVenda() {

        // Arrange
        Usuario admin = autenticarUsuario(PerfilUsuario.ADMIN);

        Produto caderno = criarProduto(
                1L, "Caderno", "15.00", "8.00", 17, true
        );

        Produto caneta = criarProduto(
                2L, "Caneta", "5.00", "2.00", 16, true
        );

        Venda venda = Venda.builder()
                .id(1L)
                .usuario(admin)
                .dataHora(LocalDateTime.now().minusHours(1))
                .valorSubtotal(new BigDecimal("65.00"))
                .desconto(BigDecimal.ZERO)
                .valorTotal(new BigDecimal("65.00"))
                .valorRecebido(new BigDecimal("65.00"))
                .troco(BigDecimal.ZERO)
                .status(StatusVenda.CONCLUIDA)
                .build();

        ItemVenda itemCaderno = ItemVenda.builder()
                .id(1L)
                .venda(venda)
                .produto(caderno)
                .quantidade(3)
                .precoUnitario(new BigDecimal("15.00"))
                .precoCustoUnitario(new BigDecimal("8.00"))
                .subtotal(new BigDecimal("45.00"))
                .build();

        ItemVenda itemCaneta = ItemVenda.builder()
                .id(2L)
                .venda(venda)
                .produto(caneta)
                .quantidade(4)
                .precoUnitario(new BigDecimal("5.00"))
                .precoCustoUnitario(new BigDecimal("2.00"))
                .subtotal(new BigDecimal("20.00"))
                .build();

        PagamentoVenda pagamento = PagamentoVenda.builder()
                .id(1L)
                .venda(venda)
                .formaPagamento(FormaPagamento.PIX)
                .valor(new BigDecimal("65.00"))
                .build();

        venda.setItens(List.of(itemCaneta, itemCaderno));
        venda.setPagamentos(List.of(pagamento));

        when(vendaRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(venda));

        when(vendaRepository.save(any(Venda.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CancelamentoVendaRequestDto request =
                new CancelamentoVendaRequestDto(
                        "Cancelamento de venda com múltiplos produtos."
                );

        // Act
        VendaResponseDto resultado =
                vendaService.cancelarVenda(1L, request);

        // Assert
        assertEquals(StatusVenda.CANCELADA, resultado.status());

        assertEquals(2, resultado.itens().size());

        assertEquals(
                new BigDecimal("65.00"),
                resultado.valorTotal()
        );

        InOrder ordem = inOrder(
                vendaRepository,
                movimentacaoEstoqueService
        );

        ordem.verify(vendaRepository)
                .findByIdForUpdate(1L);

        ordem.verify(movimentacaoEstoqueService)
                .estornarEstoqueVenda(1L, 3, 1L);

        ordem.verify(movimentacaoEstoqueService)
                .estornarEstoqueVenda(2L, 4, 1L);

        ordem.verify(vendaRepository)
                .save(venda);

        verifyNoMoreInteractions(
                vendaRepository,
                movimentacaoEstoqueService
        );

        verifyNoInteractions(produtoRepository);
    }

    @Test
    void devePreservarValoresFinanceirosAoCancelarVenda() {

        // Arrange
        Usuario admin = autenticarUsuario(PerfilUsuario.ADMIN);

        Produto produto = criarProduto(
                1L, "Caderno", "18.00", "10.00", 17, true
        );

        Venda venda = Venda.builder()
                .id(1L)
                .usuario(admin)
                .dataHora(LocalDateTime.now().minusHours(1))
                .valorSubtotal(new BigDecimal("45.00"))
                .desconto(new BigDecimal("5.00"))
                .valorTotal(new BigDecimal("40.00"))
                .valorRecebido(new BigDecimal("50.00"))
                .troco(new BigDecimal("10.00"))
                .status(StatusVenda.CONCLUIDA)
                .build();

        ItemVenda item = ItemVenda.builder()
                .id(1L)
                .venda(venda)
                .produto(produto)
                .quantidade(3)
                .precoUnitario(new BigDecimal("15.00"))
                .precoCustoUnitario(new BigDecimal("8.00"))
                .subtotal(new BigDecimal("45.00"))
                .build();

        PagamentoVenda pagamento = PagamentoVenda.builder()
                .id(1L)
                .venda(venda)
                .formaPagamento(FormaPagamento.DINHEIRO)
                .valor(new BigDecimal("50.00"))
                .build();

        venda.setItens(List.of(item));
        venda.setPagamentos(List.of(pagamento));

        when(vendaRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(venda));

        when(vendaRepository.save(any(Venda.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CancelamentoVendaRequestDto request =
                new CancelamentoVendaRequestDto(
                        "Cancelamento para devolução."
                );

        // Act
        VendaResponseDto resultado =
                vendaService.cancelarVenda(1L, request);

        // Assert
        assertEquals(StatusVenda.CANCELADA, resultado.status());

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
                new BigDecimal("50.00"),
                resultado.valorRecebido()
        );

        assertEquals(
                new BigDecimal("10.00"),
                resultado.troco()
        );

        assertEquals(1, resultado.itens().size());
        assertEquals(1, resultado.pagamentos().size());

        assertEquals(
                new BigDecimal("15.00"),
                resultado.itens().get(0).precoUnitario()
        );

        assertEquals(
                3,
                resultado.itens().get(0).quantidade()
        );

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
                new BigDecimal("8.00"),
                vendaSalva.getItens().get(0).getPrecoCustoUnitario()
        );

        assertEquals(
                new BigDecimal("15.00"),
                vendaSalva.getItens().get(0).getPrecoUnitario()
        );

        verify(movimentacaoEstoqueService)
                .estornarEstoqueVenda(1L, 3, 1L);

        verifyNoMoreInteractions(movimentacaoEstoqueService);

        verifyNoInteractions(produtoRepository);
    }

    @Test
    void deveRegistrarAuditoriaAoCancelarVenda() {

        // Arrange
        Usuario admin = autenticarUsuario(PerfilUsuario.ADMIN);

        Usuario funcionario = new Usuario();
        funcionario.setId(2L);
        funcionario.setNome("Funcionário Teste");
        funcionario.setPerfil(PerfilUsuario.FUNCIONARIO);
        funcionario.setAtivo(true);

        Produto produto = criarProduto(
                1L, "Caderno", "15.00", "8.00", 17, true
        );

        LocalDateTime dataVendaOriginal =
                LocalDateTime.now().minusHours(2);

        Venda venda = Venda.builder()
                .id(1L)
                .usuario(funcionario)
                .dataHora(dataVendaOriginal)
                .valorSubtotal(new BigDecimal("45.00"))
                .desconto(BigDecimal.ZERO)
                .valorTotal(new BigDecimal("45.00"))
                .valorRecebido(new BigDecimal("45.00"))
                .troco(BigDecimal.ZERO)
                .status(StatusVenda.CONCLUIDA)
                .build();

        ItemVenda item = ItemVenda.builder()
                .id(1L)
                .venda(venda)
                .produto(produto)
                .quantidade(3)
                .precoUnitario(new BigDecimal("15.00"))
                .precoCustoUnitario(new BigDecimal("8.00"))
                .subtotal(new BigDecimal("45.00"))
                .build();

        PagamentoVenda pagamento = PagamentoVenda.builder()
                .id(1L)
                .venda(venda)
                .formaPagamento(FormaPagamento.PIX)
                .valor(new BigDecimal("45.00"))
                .build();

        venda.setItens(List.of(item));
        venda.setPagamentos(List.of(pagamento));

        when(vendaRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(venda));

        when(vendaRepository.save(any(Venda.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CancelamentoVendaRequestDto request =
                new CancelamentoVendaRequestDto(
                        "  Erro no registro da venda.  "
                );

        LocalDateTime antesCancelamento = LocalDateTime.now();

        // Act
        VendaResponseDto resultado =
                vendaService.cancelarVenda(1L, request);

        LocalDateTime depoisCancelamento = LocalDateTime.now();

        // Assert
        assertEquals(StatusVenda.CANCELADA, resultado.status());

        assertEquals(2L, resultado.usuarioId());

        assertEquals(
                "Funcionário Teste",
                resultado.usuarioNome()
        );

        assertEquals(1L, resultado.canceladoPorId());

        assertEquals(
                "Erro no registro da venda.",
                resultado.motivoCancelamento()
        );

        assertEquals(dataVendaOriginal, resultado.dataHora());

        assertNotNull(resultado.dataHoraCancelamento());

        assertFalse(
                resultado.dataHoraCancelamento()
                        .isBefore(antesCancelamento)
        );

        assertFalse(
                resultado.dataHoraCancelamento()
                        .isAfter(depoisCancelamento)
        );

        ArgumentCaptor<Venda> vendaCaptor =
                ArgumentCaptor.forClass(Venda.class);

        verify(vendaRepository).save(vendaCaptor.capture());

        Venda vendaSalva = vendaCaptor.getValue();

        assertSame(funcionario, vendaSalva.getUsuario());

        assertSame(admin, vendaSalva.getCanceladoPor());

        verify(movimentacaoEstoqueService)
                .estornarEstoqueVenda(1L, 3, 1L);

        verifyNoMoreInteractions(movimentacaoEstoqueService);

        verifyNoInteractions(produtoRepository);
    }

    @Test
    void deveImpedirCancelamentoSemMotivoValido() {

        // Arrange
        Usuario admin = autenticarUsuario(PerfilUsuario.ADMIN);

        Venda venda = Venda.builder()
                .id(1L)
                .usuario(admin)
                .dataHora(LocalDateTime.now().minusHours(1))
                .valorSubtotal(new BigDecimal("45.00"))
                .desconto(BigDecimal.ZERO)
                .valorTotal(new BigDecimal("45.00"))
                .valorRecebido(new BigDecimal("45.00"))
                .troco(BigDecimal.ZERO)
                .status(StatusVenda.CONCLUIDA)
                .build();

        when(vendaRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(venda));

        CancelamentoVendaRequestDto request =
                new CancelamentoVendaRequestDto("   ");

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.cancelarVenda(1L, request)
        );

        assertEquals(
                "O motivo do cancelamento é obrigatório.",
                exception.getMessage()
        );

        assertEquals(
                StatusVenda.CONCLUIDA,
                venda.getStatus()
        );

        assertNull(venda.getDataHoraCancelamento());

        assertNull(venda.getMotivoCancelamento());

        assertNull(venda.getCanceladoPor());

        verify(vendaRepository, times(1))
                .findByIdForUpdate(1L);

        verify(vendaRepository, never())
                .save(any(Venda.class));

        verifyNoInteractions(
                produtoRepository,
                movimentacaoEstoqueService
        );
    }

    @Test
    void deveBuscarVendaPorIdComSucesso() {

        // Arrange
        LocalDateTime dataHora =
                LocalDateTime.of(2026, 12, 10, 14, 30);

        Venda venda = criarVendaParaConsulta(
                1L,
                2L,
                dataHora,
                StatusVenda.CONCLUIDA
        );

        when(vendaRepository.findById(1L))
                .thenReturn(Optional.of(venda));

        // Act
        VendaResponseDto resultado =
                vendaService.buscarVendaPorId(1L);

        // Assert
        assertNotNull(resultado);

        assertEquals(1L, resultado.id());
        assertEquals(2L, resultado.usuarioId());
        assertEquals("Funcionário Teste", resultado.usuarioNome());
        assertEquals(dataHora, resultado.dataHora());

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
                new BigDecimal("45.00"),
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

        assertNull(resultado.dataHoraCancelamento());
        assertNull(resultado.motivoCancelamento());
        assertNull(resultado.canceladoPorId());

        assertEquals(1, resultado.itens().size());

        var item = resultado.itens().get(0);

        assertEquals(1L, item.id());
        assertEquals(1L, item.produtoId());
        assertEquals("Caderno", item.produtoNome());
        assertEquals(3, item.quantidade());

        assertEquals(
                new BigDecimal("15.00"),
                item.precoUnitario()
        );

        assertEquals(
                new BigDecimal("45.00"),
                item.subtotal()
        );

        assertEquals(1, resultado.pagamentos().size());

        var pagamento = resultado.pagamentos().get(0);

        assertEquals(1L, pagamento.id());

        assertEquals(
                FormaPagamento.PIX,
                pagamento.formaPagamento()
        );

        assertEquals(
                new BigDecimal("45.00"),
                pagamento.valor()
        );

        verify(vendaRepository).findById(1L);

        verifyNoMoreInteractions(vendaRepository);

        verifyNoInteractions(
                produtoRepository,
                usuarioRepository,
                movimentacaoEstoqueService
        );
    }

    @Test
    void deveLancarExcecaoAoBuscarVendaInexistente() {

        // Arrange
        when(vendaRepository.findById(999L))
                .thenReturn(Optional.empty());

        // Act e Assert
        VendaNotFoundException exception = assertThrows(
                VendaNotFoundException.class,
                () -> vendaService.buscarVendaPorId(999L)
        );

        assertEquals(
                "Venda com o id: 999 não encontrada.",
                exception.getMessage()
        );

        verify(vendaRepository).findById(999L);

        verifyNoMoreInteractions(vendaRepository);

        verifyNoInteractions(
                produtoRepository,
                usuarioRepository,
                movimentacaoEstoqueService
        );
    }

    @Test
    void deveListarVendasComPaginacao() {

        // Arrange
        Pageable pageable = PageRequest.of(
                0,
                2,
                Sort.by(
                        Sort.Direction.DESC,
                        "dataHora",
                        "id"
                )
        );

        Venda venda1 = criarVendaParaConsulta(
                1L,
                2L,
                LocalDateTime.of(2026, 12, 10, 10, 0),
                StatusVenda.CONCLUIDA
        );

        Venda venda2 = criarVendaParaConsulta(
                2L,
                3L,
                LocalDateTime.of(2026, 12, 10, 15, 0),
                StatusVenda.CANCELADA
        );

        Page<Venda> pagina = new PageImpl<>(
                List.of(venda2, venda1),
                pageable,
                5
        );

        when(vendaRepository.findAll(pageable))
                .thenReturn(pagina);

        // Act
        Page<VendaResponseDto> resultado =
                vendaService.listarVendas(pageable);

        // Assert
        assertNotNull(resultado);

        assertEquals(2, resultado.getContent().size());
        assertEquals(5L, resultado.getTotalElements());
        assertEquals(3, resultado.getTotalPages());

        assertEquals(0, resultado.getNumber());
        assertEquals(2, resultado.getSize());

        assertTrue(resultado.isFirst());
        assertFalse(resultado.isLast());
        assertTrue(resultado.hasNext());

        assertEquals(pageable.getSort(), resultado.getSort());

        VendaResponseDto primeiraVenda =
                resultado.getContent().get(0);

        VendaResponseDto segundaVenda =
                resultado.getContent().get(1);

        assertEquals(2L, primeiraVenda.id());
        assertEquals(3L, primeiraVenda.usuarioId());

        assertEquals(
                StatusVenda.CANCELADA,
                primeiraVenda.status()
        );

        assertEquals(
                venda2.getDataHoraCancelamento(),
                primeiraVenda.dataHoraCancelamento()
        );

        assertEquals(
                "Cliente desistiu da compra.",
                primeiraVenda.motivoCancelamento()
        );

        assertEquals(99L, primeiraVenda.canceladoPorId());

        assertEquals(
                new BigDecimal("45.00"),
                primeiraVenda.valorTotal()
        );

        assertEquals(1L, segundaVenda.id());
        assertEquals(2L, segundaVenda.usuarioId());

        assertEquals(
                StatusVenda.CONCLUIDA,
                segundaVenda.status()
        );

        assertNull(segundaVenda.dataHoraCancelamento());
        assertNull(segundaVenda.motivoCancelamento());
        assertNull(segundaVenda.canceladoPorId());

        assertEquals(
                new BigDecimal("45.00"),
                segundaVenda.valorTotal()
        );

        verify(vendaRepository).findAll(pageable);

        verifyNoMoreInteractions(vendaRepository);

        verifyNoInteractions(
                produtoRepository,
                usuarioRepository,
                movimentacaoEstoqueService
        );
    }

    @Test
    void deveRetornarPaginaVaziaQuandoNaoExistiremVendas() {

        // Arrange
        Pageable pageable = PageRequest.of(
                0,
                10,
                Sort.by(
                        Sort.Direction.DESC,
                        "dataHora",
                        "id"
                )
        );

        when(vendaRepository.findAll(pageable))
                .thenReturn(Page.empty(pageable));

        // Act
        Page<VendaResponseDto> resultado =
                vendaService.listarVendas(pageable);

        // Assert
        assertNotNull(resultado);

        assertTrue(resultado.isEmpty());
        assertTrue(resultado.getContent().isEmpty());

        assertEquals(0L, resultado.getTotalElements());
        assertEquals(0, resultado.getTotalPages());
        assertEquals(0, resultado.getNumber());
        assertEquals(10, resultado.getSize());
        assertEquals(0, resultado.getNumberOfElements());

        assertFalse(resultado.hasNext());
        assertFalse(resultado.hasPrevious());

        assertEquals(pageable.getSort(), resultado.getSort());

        verify(vendaRepository).findAll(pageable);

        verifyNoMoreInteractions(vendaRepository);

        verifyNoInteractions(
                produtoRepository,
                usuarioRepository,
                movimentacaoEstoqueService
        );
    }

    @Test
    void deveListarVendasPorPeriodoValido() {

        // Arrange
        LocalDate dataInicial = LocalDate.of(2026, 12, 10);
        LocalDate dataFinal = LocalDate.of(2026, 12, 14);

        LocalDateTime inicioEsperado =
                LocalDateTime.of(2026, 12, 10, 0, 0);

        LocalDateTime fimEsperado =
                LocalDateTime.of(2026, 12, 15, 0, 0);

        Pageable pageable = PageRequest.of(
                0,
                10,
                Sort.by(
                        Sort.Direction.DESC,
                        "dataHora",
                        "id"
                )
        );

        Venda venda1 = criarVendaParaConsulta(
                1L,
                2L,
                LocalDateTime.of(2026, 12, 10, 0, 0),
                StatusVenda.CONCLUIDA
        );

        Venda venda2 = criarVendaParaConsulta(
                2L,
                3L,
                LocalDateTime.of(
                        2026, 12, 14, 23, 59, 59
                ),
                StatusVenda.CANCELADA
        );

        Page<Venda> pagina = new PageImpl<>(
                List.of(venda2, venda1),
                pageable,
                2
        );

        when(vendaRepository
                .findByDataHoraGreaterThanEqualAndDataHoraLessThan(
                        inicioEsperado,
                        fimEsperado,
                        pageable
                ))
                .thenReturn(pagina);

        // Act
        Page<VendaResponseDto> resultado =
                vendaService.listarVendasPorPeriodo(
                        dataInicial,
                        dataFinal,
                        pageable
                );

        // Assert
        assertNotNull(resultado);

        assertEquals(2L, resultado.getTotalElements());
        assertEquals(1, resultado.getTotalPages());
        assertEquals(2, resultado.getNumberOfElements());
        assertEquals(0, resultado.getNumber());
        assertEquals(10, resultado.getSize());

        assertTrue(resultado.isFirst());
        assertTrue(resultado.isLast());

        assertEquals(pageable.getSort(), resultado.getSort());

        VendaResponseDto primeiraVenda =
                resultado.getContent().get(0);

        VendaResponseDto segundaVenda =
                resultado.getContent().get(1);

        assertEquals(2L, primeiraVenda.id());
        assertEquals(3L, primeiraVenda.usuarioId());
        assertEquals(venda2.getDataHora(), primeiraVenda.dataHora());

        assertEquals(
                StatusVenda.CANCELADA,
                primeiraVenda.status()
        );

        assertEquals(99L, primeiraVenda.canceladoPorId());

        assertEquals(
                new BigDecimal("45.00"),
                primeiraVenda.valorTotal()
        );

        assertEquals(1L, segundaVenda.id());
        assertEquals(2L, segundaVenda.usuarioId());
        assertEquals(venda1.getDataHora(), segundaVenda.dataHora());

        assertEquals(
                StatusVenda.CONCLUIDA,
                segundaVenda.status()
        );

        assertNull(segundaVenda.canceladoPorId());

        assertEquals(
                new BigDecimal("45.00"),
                segundaVenda.valorTotal()
        );

        verify(vendaRepository)
                .findByDataHoraGreaterThanEqualAndDataHoraLessThan(
                        inicioEsperado,
                        fimEsperado,
                        pageable
                );

        verifyNoMoreInteractions(vendaRepository);

        verifyNoInteractions(
                produtoRepository,
                usuarioRepository,
                movimentacaoEstoqueService
        );
    }

    @Test
    void deveImpedirConsultaDeVendasComDataInicialNula() {

        // Arrange
        LocalDate dataFinal = LocalDate.of(2026, 12, 14);

        Pageable pageable = PageRequest.of(0, 10);

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.listarVendasPorPeriodo(
                        null,
                        dataFinal,
                        pageable
                )
        );

        assertEquals(
                "As datas inicial e final são obrigatórias.",
                exception.getMessage()
        );

        verifyNoInteractions(
                vendaRepository,
                produtoRepository,
                usuarioRepository,
                movimentacaoEstoqueService
        );
    }

    @Test
    void deveImpedirConsultaDeVendasComDataFinalNula() {

        // Arrange
        LocalDate dataInicial = LocalDate.of(2026, 12, 10);

        Pageable pageable = PageRequest.of(0, 10);

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.listarVendasPorPeriodo(
                        dataInicial,
                        null,
                        pageable
                )
        );

        assertEquals(
                "As datas inicial e final são obrigatórias.",
                exception.getMessage()
        );

        verifyNoInteractions(
                vendaRepository,
                produtoRepository,
                usuarioRepository,
                movimentacaoEstoqueService
        );
    }

    @Test
    void deveImpedirConsultaDeVendasComPeriodoInvertido() {

        // Arrange
        LocalDate dataInicial = LocalDate.of(2026, 12, 14);
        LocalDate dataFinal = LocalDate.of(2026, 12, 10);

        Pageable pageable = PageRequest.of(0, 10);

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.listarVendasPorPeriodo(
                        dataInicial,
                        dataFinal,
                        pageable
                )
        );

        assertEquals(
                "A data inicial não pode ser posterior à data final.",
                exception.getMessage()
        );

        verifyNoInteractions(
                vendaRepository,
                produtoRepository,
                usuarioRepository,
                movimentacaoEstoqueService
        );
    }

    @Test
    void deveRetornarPaginaVaziaAoConsultarPeriodoSemVendas() {

        // Arrange
        LocalDate dataInicial = LocalDate.of(2026, 12, 10);
        LocalDate dataFinal = LocalDate.of(2026, 12, 10);

        LocalDateTime inicioEsperado =
                LocalDateTime.of(2026, 12, 10, 0, 0);

        LocalDateTime fimEsperado =
                LocalDateTime.of(2026, 12, 11, 0, 0);

        Pageable pageable = PageRequest.of(0, 10);

        when(vendaRepository
                .findByDataHoraGreaterThanEqualAndDataHoraLessThan(
                        inicioEsperado,
                        fimEsperado,
                        pageable
                ))
                .thenReturn(Page.empty(pageable));

        // Act
        Page<VendaResponseDto> resultado =
                vendaService.listarVendasPorPeriodo(
                        dataInicial,
                        dataFinal,
                        pageable
                );

        // Assert
        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());

        assertEquals(0L, resultado.getTotalElements());
        assertEquals(0, resultado.getTotalPages());
        assertEquals(0, resultado.getNumber());
        assertEquals(10, resultado.getSize());

        assertFalse(resultado.hasNext());

        verify(vendaRepository)
                .findByDataHoraGreaterThanEqualAndDataHoraLessThan(
                        inicioEsperado,
                        fimEsperado,
                        pageable
                );

        verifyNoMoreInteractions(vendaRepository);

        verifyNoInteractions(
                produtoRepository,
                usuarioRepository,
                movimentacaoEstoqueService
        );
    }

    @Test
    void deveListarVendasPorUsuarioExistente() {

        // Arrange
        Long usuarioId = 2L;

        Pageable pageable = PageRequest.of(
                0,
                2,
                Sort.by(
                        Sort.Direction.DESC,
                        "dataHora",
                        "id"
                )
        );

        Venda venda1 = criarVendaParaConsulta(
                1L,
                usuarioId,
                LocalDateTime.of(2026, 12, 10, 10, 0),
                StatusVenda.CONCLUIDA
        );

        Venda venda2 = criarVendaParaConsulta(
                2L,
                usuarioId,
                LocalDateTime.of(2026, 12, 11, 15, 0),
                StatusVenda.CANCELADA
        );

        Page<Venda> pagina = new PageImpl<>(
                List.of(venda2, venda1),
                pageable,
                5
        );

        when(usuarioRepository.existsById(usuarioId))
                .thenReturn(true);

        when(vendaRepository.findByUsuarioId(
                usuarioId,
                pageable
        )).thenReturn(pagina);

        // Act
        Page<VendaResponseDto> resultado =
                vendaService.listarVendasPorUsuario(
                        usuarioId,
                        pageable
                );

        // Assert
        assertNotNull(resultado);

        assertEquals(5L, resultado.getTotalElements());
        assertEquals(3, resultado.getTotalPages());
        assertEquals(2, resultado.getNumberOfElements());
        assertEquals(0, resultado.getNumber());
        assertEquals(2, resultado.getSize());

        assertTrue(resultado.isFirst());
        assertFalse(resultado.isLast());
        assertTrue(resultado.hasNext());

        assertEquals(pageable.getSort(), resultado.getSort());

        VendaResponseDto primeiraVenda =
                resultado.getContent().get(0);

        VendaResponseDto segundaVenda =
                resultado.getContent().get(1);

        assertEquals(2L, primeiraVenda.id());
        assertEquals(usuarioId, primeiraVenda.usuarioId());

        assertEquals(
                StatusVenda.CANCELADA,
                primeiraVenda.status()
        );

        assertEquals(99L, primeiraVenda.canceladoPorId());

        assertEquals(
                new BigDecimal("45.00"),
                primeiraVenda.valorTotal()
        );

        assertEquals(1L, segundaVenda.id());
        assertEquals(usuarioId, segundaVenda.usuarioId());

        assertEquals(
                StatusVenda.CONCLUIDA,
                segundaVenda.status()
        );

        assertNull(segundaVenda.canceladoPorId());

        assertEquals(
                new BigDecimal("45.00"),
                segundaVenda.valorTotal()
        );

        InOrder inOrder = inOrder(
                usuarioRepository,
                vendaRepository
        );

        inOrder.verify(usuarioRepository)
                .existsById(usuarioId);

        inOrder.verify(vendaRepository)
                .findByUsuarioId(usuarioId, pageable);

        verifyNoMoreInteractions(
                usuarioRepository,
                vendaRepository
        );

        verifyNoInteractions(
                produtoRepository,
                movimentacaoEstoqueService
        );
    }

    @Test
    void deveRetornarPaginaVaziaQuandoUsuarioNaoPossuirVendas() {

        // Arrange
        Long usuarioId = 3L;

        Pageable pageable = PageRequest.of(0, 10);

        when(usuarioRepository.existsById(usuarioId))
                .thenReturn(true);

        when(vendaRepository.findByUsuarioId(
                usuarioId,
                pageable
        )).thenReturn(Page.empty(pageable));

        // Act
        Page<VendaResponseDto> resultado =
                vendaService.listarVendasPorUsuario(
                        usuarioId,
                        pageable
                );

        // Assert
        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());
        assertTrue(resultado.getContent().isEmpty());

        assertEquals(0L, resultado.getTotalElements());
        assertEquals(0, resultado.getTotalPages());
        assertEquals(0, resultado.getNumber());
        assertEquals(10, resultado.getSize());
        assertEquals(0, resultado.getNumberOfElements());

        assertFalse(resultado.hasNext());
        assertFalse(resultado.hasPrevious());

        verify(usuarioRepository)
                .existsById(usuarioId);

        verify(vendaRepository)
                .findByUsuarioId(usuarioId, pageable);

        verifyNoMoreInteractions(
                usuarioRepository,
                vendaRepository
        );

        verifyNoInteractions(
                produtoRepository,
                movimentacaoEstoqueService
        );
    }

    @Test
    void deveImpedirConsultaDeVendasDeUsuarioInexistente() {

        // Arrange
        Long usuarioId = 999L;

        Pageable pageable = PageRequest.of(0, 10);

        when(usuarioRepository.existsById(usuarioId))
                .thenReturn(false);

        // Act e Assert
        UsuarioNotFoundException exception = assertThrows(
                UsuarioNotFoundException.class,
                () -> vendaService.listarVendasPorUsuario(
                        usuarioId,
                        pageable
                )
        );

        assertEquals(
                "Usuário com o id: 999 não encontrado.",
                exception.getMessage()
        );

        verify(usuarioRepository)
                .existsById(usuarioId);

        verifyNoMoreInteractions(usuarioRepository);

        verifyNoInteractions(
                vendaRepository,
                produtoRepository,
                movimentacaoEstoqueService
        );
    }

    @Test
    void deveListarVendasComFiltrosNaoInformados() {

        // Arrange
        Pageable pageable = PageRequest.of(
                0, 10,
                Sort.by(Sort.Direction.DESC, "dataHora", "id")
        );

        Venda venda = criarVendaParaConsulta(
                1L,
                2L,
                LocalDateTime.of(2026, 12, 15, 10, 0),
                StatusVenda.CONCLUIDA
        );

        when(vendaRepository.findAll(
                any(Specification.class),
                eq(pageable)
        )).thenReturn(
                new PageImpl<>(List.of(venda), pageable, 1)
        );

        // Act
        Page<VendaResponseDto> resultado =
                vendaService.listarVendasComFiltros(
                        null, null, null, null, pageable
                );

        // Assert
        assertNotNull(resultado);
        assertEquals(1L, resultado.getTotalElements());
        assertEquals(1, resultado.getContent().size());
        assertEquals(1L, resultado.getContent().get(0).id());
        assertEquals(pageable.getSort(), resultado.getSort());

        verify(vendaRepository).findAll(
                any(Specification.class),
                eq(pageable)
        );

        verifyNoInteractions(
                usuarioRepository,
                produtoRepository,
                movimentacaoEstoqueService
        );

        verifyNoMoreInteractions(vendaRepository);
    }

    @Test
    void deveListarVendasComTodosOsFiltrosCombinados() {

        // Arrange
        LocalDate dataInicial = LocalDate.of(2026, 12, 14);
        LocalDate dataFinal = LocalDate.of(2026, 12, 15);

        Long usuarioId = 2L;

        Pageable pageable = PageRequest.of(
                0, 2,
                Sort.by(Sort.Direction.DESC, "dataHora", "id")
        );

        Venda venda1 = criarVendaParaConsulta(
                1L,
                usuarioId,
                LocalDateTime.of(2026, 12, 14, 10, 0),
                StatusVenda.CONCLUIDA
        );

        Venda venda2 = criarVendaParaConsulta(
                2L,
                usuarioId,
                LocalDateTime.of(2026, 12, 15, 15, 0),
                StatusVenda.CONCLUIDA
        );

        when(usuarioRepository.existsById(usuarioId))
                .thenReturn(true);

        when(vendaRepository.findAll(
                any(Specification.class),
                eq(pageable)
        )).thenReturn(
                new PageImpl<>(
                        List.of(venda2, venda1),
                        pageable,
                        5
                )
        );

        // Act
        Page<VendaResponseDto> resultado =
                vendaService.listarVendasComFiltros(
                        dataInicial,
                        dataFinal,
                        usuarioId,
                        StatusVenda.CONCLUIDA,
                        pageable
                );

        // Assert
        assertNotNull(resultado);
        assertEquals(5L, resultado.getTotalElements());
        assertEquals(3, resultado.getTotalPages());
        assertEquals(2, resultado.getNumberOfElements());

        assertTrue(resultado.isFirst());
        assertFalse(resultado.isLast());
        assertTrue(resultado.hasNext());

        assertEquals(pageable.getSort(), resultado.getSort());

        assertEquals(2L, resultado.getContent().get(0).id());
        assertEquals(1L, resultado.getContent().get(1).id());

        assertTrue(resultado.getContent().stream()
                .allMatch(venda ->
                        venda.usuarioId().equals(usuarioId)
                                && venda.status() == StatusVenda.CONCLUIDA
                ));

        verify(usuarioRepository).existsById(usuarioId);

        verify(vendaRepository).findAll(
                any(Specification.class),
                eq(pageable)
        );

        verifyNoMoreInteractions(
                usuarioRepository,
                vendaRepository
        );

        verifyNoInteractions(
                produtoRepository,
                movimentacaoEstoqueService
        );
    }

    @Test
    void deveRetornarPaginaVaziaQuandoFiltrosNaoEncontraremVendas() {

        // Arrange
        Pageable pageable = PageRequest.of(0, 10);

        when(vendaRepository.findAll(
                any(Specification.class),
                eq(pageable)
        )).thenReturn(Page.empty(pageable));

        // Act
        Page<VendaResponseDto> resultado =
                vendaService.listarVendasComFiltros(
                        LocalDate.of(2026, 12, 16),
                        LocalDate.of(2026, 12, 16),
                        null,
                        StatusVenda.CANCELADA,
                        pageable
                );

        // Assert
        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());
        assertEquals(0L, resultado.getTotalElements());
        assertEquals(0, resultado.getTotalPages());
        assertEquals(0, resultado.getNumberOfElements());
        assertEquals(10, resultado.getSize());

        verify(vendaRepository).findAll(
                any(Specification.class),
                eq(pageable)
        );

        verifyNoMoreInteractions(vendaRepository);

        verifyNoInteractions(
                usuarioRepository,
                produtoRepository,
                movimentacaoEstoqueService
        );
    }

    @Test
    void deveImpedirConsultaComFiltrosDeDatasInvertidas() {

        // Arrange
        Pageable pageable = PageRequest.of(0, 10);

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.listarVendasComFiltros(
                        LocalDate.of(2026, 12, 15),
                        LocalDate.of(2026, 12, 14),
                        null,
                        null,
                        pageable
                )
        );

        assertEquals(
                "A data inicial não pode ser posterior à data final.",
                exception.getMessage()
        );

        verifyNoInteractions(
                vendaRepository,
                usuarioRepository,
                produtoRepository,
                movimentacaoEstoqueService
        );
    }

    @Test
    void deveImpedirConsultaComFiltroDeUsuarioIdZero() {

        // Arrange
        Pageable pageable = PageRequest.of(0, 10);

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.listarVendasComFiltros(
                        null, null, 0L, null, pageable
                )
        );

        assertEquals(
                "O ID do usuário deve ser maior que zero.",
                exception.getMessage()
        );

        verifyNoInteractions(
                vendaRepository,
                usuarioRepository,
                produtoRepository,
                movimentacaoEstoqueService
        );
    }

    @Test
    void deveImpedirConsultaComFiltroDeUsuarioIdNegativo() {

        // Arrange
        Pageable pageable = PageRequest.of(0, 10);

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.listarVendasComFiltros(
                        null, null, -1L, null, pageable
                )
        );

        assertEquals(
                "O ID do usuário deve ser maior que zero.",
                exception.getMessage()
        );

        verifyNoInteractions(
                vendaRepository,
                usuarioRepository,
                produtoRepository,
                movimentacaoEstoqueService
        );
    }

    @Test
    void deveImpedirConsultaComFiltroDeUsuarioInexistente() {

        // Arrange
        Long usuarioId = 999L;

        Pageable pageable = PageRequest.of(0, 10);

        when(usuarioRepository.existsById(usuarioId))
                .thenReturn(false);

        // Act e Assert
        UsuarioNotFoundException exception = assertThrows(
                UsuarioNotFoundException.class,
                () -> vendaService.listarVendasComFiltros(
                        null, null, usuarioId, null, pageable
                )
        );

        assertEquals(
                "Usuário com o id: 999 não encontrado.",
                exception.getMessage()
        );

        verify(usuarioRepository).existsById(usuarioId);

        verifyNoMoreInteractions(usuarioRepository);

        verifyNoInteractions(
                vendaRepository,
                produtoRepository,
                movimentacaoEstoqueService
        );
    }

    @Test
    void devePermitirConsultaComApenasUmaDasDatas() {

        // Arrange
        LocalDate data = LocalDate.of(2026, 12, 15);

        Pageable pageable = PageRequest.of(0, 10);

        when(vendaRepository.findAll(
                any(Specification.class),
                eq(pageable)
        )).thenReturn(Page.empty(pageable));

        // Act
        Page<VendaResponseDto> resultadoDataInicial =
                vendaService.listarVendasComFiltros(
                        data, null, null, null, pageable
                );

        Page<VendaResponseDto> resultadoDataFinal =
                vendaService.listarVendasComFiltros(
                        null, data, null, null, pageable
                );

        // Assert
        assertNotNull(resultadoDataInicial);
        assertNotNull(resultadoDataFinal);

        assertTrue(resultadoDataInicial.isEmpty());
        assertTrue(resultadoDataFinal.isEmpty());

        verify(vendaRepository, times(2)).findAll(
                any(Specification.class),
                eq(pageable)
        );

        verifyNoMoreInteractions(vendaRepository);

        verifyNoInteractions(
                usuarioRepository,
                produtoRepository,
                movimentacaoEstoqueService
        );
    }
}