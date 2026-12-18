package br.com.papelaria.estoque.service;

import br.com.papelaria.estoque.config.UsuarioDetails;
import br.com.papelaria.estoque.dto.request.*;
import br.com.papelaria.estoque.dto.response.VendaRegistroResultadoDto;
import br.com.papelaria.estoque.entity.*;
import br.com.papelaria.estoque.entity.enums.*;
import br.com.papelaria.estoque.exception.ConflictException;
import br.com.papelaria.estoque.repository.ProdutoRepository;
import br.com.papelaria.estoque.repository.UsuarioRepository;
import br.com.papelaria.estoque.repository.VendaRepository;
import br.com.papelaria.estoque.repository.VendaIdempotenciaRepository;
import br.com.papelaria.estoque.util.VendaIdempotenciaUtils;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.TestInfo;

import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VendaServiceIdempotenciaTest {

    private static final String CHAVE =
            "550e8400-e29b-41d4-a716-446655440000";

    private static final UUID CHAVE_UUID =
            UUID.fromString(CHAVE);

    private static final String SEGUNDA_CHAVE =
            "550e8400-e29b-41d4-a716-446655440001";

    private static final UUID SEGUNDA_CHAVE_UUID =
            UUID.fromString(SEGUNDA_CHAVE);

    private static final String HASH_REFERENCIA =
            "60571e1eb60a6a5b6459f0fec22f510a893842afd202495f817e29093a5b841c";

    private static final String MENSAGEM_CONFLITO_DADOS =
            "A chave de idempotência já foi utilizada com dados diferentes.";

    private static final String MENSAGEM_CONFLITO_USUARIO =
            "A chave de idempotência já está em utilização.";

    private static final LocalDateTime DATA_VENDA =
            LocalDateTime.of(2026, 12, 17, 14, 30);

    @Mock
    private VendaRepository vendaRepository;

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private MovimentacaoEstoqueService movimentacaoEstoqueService;

    @Mock
    private VendaIdempotenciaRepository vendaIdempotenciaRepository;

    @InjectMocks
    private VendaService vendaService;

    private Usuario usuario;

    @BeforeEach
    void configurarAutenticacao(TestInfo testInfo) {

        usuario = criarUsuario(
                2L,
                "Administrador",
                PerfilUsuario.ADMIN
        );

        String nomeTeste = testInfo.getTestMethod()
                .orElseThrow()
                .getName();

        boolean testeComFuncionario =
                nomeTeste.equals(
                        "deveImpedirFuncionarioDeRecuperarVendaDoAdministrador"
                )
                        || nomeTeste.equals(
                        "devePriorizarConflitoDeUsuarioSobreConflitoDeDados"
                );

        if (!testeComFuncionario) {
            autenticarUsuario(usuario);
        }
    }

    @AfterEach
    void limparContextoSeguranca() {

        SecurityContextHolder.clearContext();
    }

    // ==========================================
    // MÉTODOS AUXILIARES
    // ==========================================

    private Usuario criarUsuario(
            Long id,
            String nome,
            PerfilUsuario perfil
    ) {

        Usuario novoUsuario = new Usuario();

        novoUsuario.setId(id);
        novoUsuario.setNome(nome);
        novoUsuario.setPerfil(perfil);
        novoUsuario.setAtivo(true);

        return novoUsuario;
    }

    private void autenticarUsuario(
            Usuario usuarioAutenticado
    ) {

        UsuarioDetails usuarioDetails =
                mock(UsuarioDetails.class);

        when(usuarioDetails.getId())
                .thenReturn(usuarioAutenticado.getId());

        Authentication authentication =
                mock(Authentication.class);

        when(authentication.isAuthenticated())
                .thenReturn(true);

        when(authentication.getPrincipal())
                .thenReturn(usuarioDetails);

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        when(usuarioRepository.findById(
                usuarioAutenticado.getId()
        )).thenReturn(Optional.of(usuarioAutenticado));
    }

    private VendaRequestDto criarRequisicao(
            Long produtoId,
            Integer quantidade,
            FormaPagamento formaPagamento,
            String valorPagamento,
            BigDecimal desconto
    ) {

        return new VendaRequestDto(
                List.of(
                        new ItemVendaRequestDto(
                                produtoId,
                                quantidade
                        )
                ),
                List.of(
                        new PagamentoVendaRequestDto(
                                formaPagamento,
                                new BigDecimal(valorPagamento)
                        )
                ),
                desconto
        );
    }

    private VendaRequestDto criarRequisicaoPadrao() {

        return criarRequisicao(
                7L,
                2,
                FormaPagamento.PIX,
                "10.00",
                BigDecimal.ZERO
        );
    }

    private Produto criarProduto() {

        Produto produto = new Produto();

        produto.setId(7L);
        produto.setNome("Produto Teste Estoque React");
        produto.setPrecoVenda(new BigDecimal("5.00"));
        produto.setPrecoCusto(new BigDecimal("2.50"));
        produto.setQuantidadeEstoque(25);
        produto.setAtivo(true);

        return produto;
    }

    private Venda criarVendaExistente(
            VendaRequestDto request
    ) {

        Produto produto = criarProduto();

        Venda venda = Venda.builder()
                .id(25L)
                .usuario(usuario)
                .dataHora(DATA_VENDA)
                .status(StatusVenda.CONCLUIDA)
                .valorSubtotal(new BigDecimal("10.00"))
                .desconto(BigDecimal.ZERO)
                .valorTotal(new BigDecimal("10.00"))
                .valorRecebido(new BigDecimal("10.00"))
                .troco(BigDecimal.ZERO)
                .chaveIdempotencia(CHAVE_UUID)
                .hashRequisicao(
                        VendaIdempotenciaUtils.calcularHash(request)
                )
                .build();

        ItemVenda item = ItemVenda.builder()
                .id(101L)
                .venda(venda)
                .produto(produto)
                .quantidade(2)
                .precoUnitario(new BigDecimal("5.00"))
                .precoCustoUnitario(new BigDecimal("2.50"))
                .subtotal(new BigDecimal("10.00"))
                .build();

        PagamentoVenda pagamento = PagamentoVenda.builder()
                .id(201L)
                .venda(venda)
                .formaPagamento(FormaPagamento.PIX)
                .valor(new BigDecimal("10.00"))
                .build();

        venda.setItens(List.of(item));
        venda.setPagamentos(List.of(pagamento));

        return venda;
    }

    private void configurarNovaVenda() {

        when(vendaRepository
                .findByChaveIdempotencia(CHAVE_UUID))
                .thenReturn(Optional.empty());

        when(produtoRepository.findByIdForUpdate(7L))
                .thenReturn(Optional.of(criarProduto()));

        when(vendaRepository.save(any(Venda.class)))
                .thenAnswer(invocation -> {

                    Venda venda = invocation.getArgument(0);

                    venda.setId(25L);

                    return venda;
                });
    }

    private void configurarVendaExistente(
            Venda venda
    ) {

        when(vendaRepository
                .findByChaveIdempotencia(CHAVE_UUID))
                .thenReturn(Optional.of(venda));
    }

    private void verificarAusenciaDeNovaVenda() {

        verify(vendaIdempotenciaRepository)
                .bloquearChave(CHAVE_UUID);

        verify(vendaRepository)
                .findByChaveIdempotencia(CHAVE_UUID);

        verify(vendaRepository, never())
                .save(any(Venda.class));

        verifyNoMoreInteractions(vendaRepository);

        verifyNoInteractions(
                produtoRepository,
                movimentacaoEstoqueService
        );
    }

    private void verificarRejeicaoAntesDoBloqueio() {

        verifyNoInteractions(
                vendaIdempotenciaRepository,
                vendaRepository,
                produtoRepository,
                movimentacaoEstoqueService
        );
    }

    private void verificarConflitoDeDados(
            VendaRequestDto requestAlterado
    ) {

        Venda vendaExistente =
                criarVendaExistente(
                        criarRequisicaoPadrao()
                );

        configurarVendaExistente(vendaExistente);

        ConflictException exception =
                assertThrows(
                        ConflictException.class,
                        () -> vendaService.registrarVenda(
                                requestAlterado,
                                CHAVE
                        )
                );

        assertEquals(
                MENSAGEM_CONFLITO_DADOS,
                exception.getMessage()
        );

        assertEquals(
                HASH_REFERENCIA,
                vendaExistente.getHashRequisicao()
        );

        assertEquals(
                CHAVE_UUID,
                vendaExistente.getChaveIdempotencia()
        );

        assertEquals(
                StatusVenda.CONCLUIDA,
                vendaExistente.getStatus()
        );

        assertEquals(
                new BigDecimal("10.00"),
                vendaExistente.getValorTotal()
        );

        verificarAusenciaDeNovaVenda();
    }

    private void verificarConflitoDeUsuario(
            Venda vendaExistente,
            VendaRequestDto request
    ) {

        configurarVendaExistente(vendaExistente);

        ConflictException exception =
                assertThrows(
                        ConflictException.class,
                        () -> vendaService.registrarVenda(
                                request,
                                CHAVE
                        )
                );

        assertEquals(
                MENSAGEM_CONFLITO_USUARIO,
                exception.getMessage()
        );

        assertEquals(
                HASH_REFERENCIA,
                vendaExistente.getHashRequisicao()
        );

        assertEquals(
                CHAVE_UUID,
                vendaExistente.getChaveIdempotencia()
        );

        assertEquals(
                StatusVenda.CONCLUIDA,
                vendaExistente.getStatus()
        );

        verificarAusenciaDeNovaVenda();
    }

    // ==========================================
    // REGISTRO DE NOVA VENDA
    // ==========================================

    @Test
    void devePersistirChaveEHashAoRegistrarNovaVenda() {

        configurarNovaVenda();

        VendaRegistroResultadoDto resultado =
                vendaService.registrarVenda(
                        criarRequisicaoPadrao(),
                        CHAVE
                );

        assertTrue(resultado.novaVenda());

        assertEquals(25L, resultado.venda().id());

        assertEquals(
                StatusVenda.CONCLUIDA,
                resultado.venda().status()
        );

        ArgumentCaptor<Venda> captor =
                ArgumentCaptor.forClass(Venda.class);

        verify(vendaRepository)
                .save(captor.capture());

        Venda vendaSalva = captor.getValue();

        assertEquals(
                CHAVE_UUID,
                vendaSalva.getChaveIdempotencia()
        );

        assertEquals(
                HASH_REFERENCIA,
                vendaSalva.getHashRequisicao()
        );

        assertEquals(
                usuario.getId(),
                vendaSalva.getUsuario().getId()
        );

        assertEquals(
                new BigDecimal("10.00"),
                vendaSalva.getValorTotal()
        );

        assertEquals(1, vendaSalva.getItens().size());

        assertEquals(1, vendaSalva.getPagamentos().size());

        verify(vendaIdempotenciaRepository)
                .bloquearChave(CHAVE_UUID);

        verify(vendaRepository)
                .findByChaveIdempotencia(CHAVE_UUID);

        verify(movimentacaoEstoqueService)
                .registrarMovimentacao(
                        any(MovimentacaoRequestDto.class)
                );
    }

    @Test
    void deveBloquearChaveAntesDeConsultarERegistrarVenda() {

        configurarNovaVenda();

        VendaRegistroResultadoDto resultado =
                vendaService.registrarVenda(
                        criarRequisicaoPadrao(),
                        CHAVE
                );

        assertTrue(resultado.novaVenda());

        InOrder ordem = inOrder(
                usuarioRepository,
                vendaIdempotenciaRepository,
                vendaRepository,
                produtoRepository,
                movimentacaoEstoqueService
        );

        ordem.verify(usuarioRepository)
                .findById(2L);

        ordem.verify(vendaIdempotenciaRepository)
                .bloquearChave(CHAVE_UUID);

        ordem.verify(vendaRepository)
                .findByChaveIdempotencia(CHAVE_UUID);

        ordem.verify(produtoRepository)
                .findByIdForUpdate(7L);

        ordem.verify(vendaRepository)
                .save(any(Venda.class));

        ordem.verify(movimentacaoEstoqueService)
                .registrarMovimentacao(
                        any(MovimentacaoRequestDto.class)
                );

        ordem.verifyNoMoreInteractions();
    }

    // ==========================================
    // RECUPERAÇÃO IDEMPOTENTE
    // ==========================================

    @Test
    void deveRecuperarVendaExistenteComMesmaChaveEHash() {

        VendaRequestDto request =
                criarRequisicaoPadrao();

        Venda vendaExistente =
                criarVendaExistente(request);

        configurarVendaExistente(vendaExistente);

        VendaRegistroResultadoDto resultado =
                vendaService.registrarVenda(
                        request,
                        CHAVE
                );

        assertFalse(resultado.novaVenda());

        assertEquals(25L, resultado.venda().id());

        assertEquals(2L, resultado.venda().usuarioId());

        assertEquals(
                DATA_VENDA,
                resultado.venda().dataHora()
        );

        assertEquals(
                StatusVenda.CONCLUIDA,
                resultado.venda().status()
        );

        assertEquals(
                new BigDecimal("10.00"),
                resultado.venda().valorTotal()
        );

        assertEquals(
                1,
                resultado.venda().itens().size()
        );

        assertEquals(
                101L,
                resultado.venda().itens().get(0).id()
        );

        assertEquals(
                2,
                resultado.venda().itens().get(0).quantidade()
        );

        assertEquals(
                1,
                resultado.venda().pagamentos().size()
        );

        assertEquals(
                201L,
                resultado.venda().pagamentos().get(0).id()
        );

        assertEquals(
                FormaPagamento.PIX,
                resultado.venda().pagamentos()
                        .get(0).formaPagamento()
        );

        assertEquals(
                HASH_REFERENCIA,
                vendaExistente.getHashRequisicao()
        );

        verificarAusenciaDeNovaVenda();
    }

    @Test
    void deveRecuperarVendaComRequisicaoSemanticamenteEquivalente() {

        Venda vendaExistente =
                criarVendaExistente(
                        criarRequisicaoPadrao()
                );

        VendaRequestDto requestEquivalente =
                new VendaRequestDto(
                        List.of(
                                new ItemVendaRequestDto(7L, 1),
                                new ItemVendaRequestDto(7L, 1)
                        ),
                        List.of(
                                new PagamentoVendaRequestDto(
                                        FormaPagamento.PIX,
                                        new BigDecimal("10")
                                )
                        ),
                        new BigDecimal("0.00")
                );

        configurarVendaExistente(vendaExistente);

        VendaRegistroResultadoDto resultado =
                vendaService.registrarVenda(
                        requestEquivalente,
                        CHAVE
                );

        assertFalse(resultado.novaVenda());

        assertEquals(25L, resultado.venda().id());

        assertEquals(
                1,
                resultado.venda().itens().size()
        );

        assertEquals(
                2,
                resultado.venda().itens().get(0).quantidade()
        );

        assertEquals(
                DATA_VENDA,
                resultado.venda().dataHora()
        );

        verificarAusenciaDeNovaVenda();
    }

    @Test
    void deveRecuperarVendaMesmoQuandoProdutoEstiverInativo() {

        VendaRequestDto request =
                criarRequisicaoPadrao();

        Venda vendaExistente =
                criarVendaExistente(request);

        Produto produto =
                vendaExistente.getItens()
                        .get(0).getProduto();

        produto.setAtivo(false);
        produto.setQuantidadeEstoque(0);
        produto.setPrecoVenda(new BigDecimal("8.00"));

        configurarVendaExistente(vendaExistente);

        VendaRegistroResultadoDto resultado =
                vendaService.registrarVenda(
                        request,
                        CHAVE
                );

        assertFalse(resultado.novaVenda());

        assertEquals(25L, resultado.venda().id());

        assertEquals(
                new BigDecimal("10.00"),
                resultado.venda().valorTotal()
        );

        assertEquals(
                new BigDecimal("5.00"),
                resultado.venda().itens()
                        .get(0).precoUnitario()
        );

        assertFalse(produto.getAtivo());

        assertEquals(
                0,
                produto.getQuantidadeEstoque()
        );

        verificarAusenciaDeNovaVenda();
    }

    @Test
    void deveRecuperarVendaCanceladaSemReativaLa() {

        VendaRequestDto request =
                criarRequisicaoPadrao();

        Venda vendaExistente =
                criarVendaExistente(request);

        LocalDateTime dataCancelamento =
                DATA_VENDA.plusHours(1);

        vendaExistente.setStatus(StatusVenda.CANCELADA);

        vendaExistente.setDataHoraCancelamento(
                dataCancelamento
        );

        vendaExistente.setMotivoCancelamento(
                "Cancelamento de teste."
        );

        vendaExistente.setCanceladoPor(usuario);

        configurarVendaExistente(vendaExistente);

        VendaRegistroResultadoDto resultado =
                vendaService.registrarVenda(
                        request,
                        CHAVE
                );

        assertFalse(resultado.novaVenda());

        assertEquals(25L, resultado.venda().id());

        assertEquals(
                StatusVenda.CANCELADA,
                resultado.venda().status()
        );

        assertEquals(
                dataCancelamento,
                resultado.venda().dataHoraCancelamento()
        );

        assertEquals(
                "Cancelamento de teste.",
                resultado.venda().motivoCancelamento()
        );

        assertEquals(
                2L,
                resultado.venda().canceladoPorId()
        );

        assertEquals(
                new BigDecimal("10.00"),
                resultado.venda().valorTotal()
        );

        assertEquals(
                StatusVenda.CANCELADA,
                vendaExistente.getStatus()
        );

        verificarAusenciaDeNovaVenda();
    }

    // ==========================================
    // CHAVES DISTINTAS
    // ==========================================

    @Test
    void devePermitirVendasIndependentesComChavesDiferentes() {

        VendaRequestDto request =
                criarRequisicaoPadrao();

        when(vendaRepository
                .findByChaveIdempotencia(CHAVE_UUID))
                .thenReturn(Optional.empty());

        when(vendaRepository
                .findByChaveIdempotencia(SEGUNDA_CHAVE_UUID))
                .thenReturn(Optional.empty());

        when(produtoRepository.findByIdForUpdate(7L))
                .thenReturn(Optional.of(criarProduto()));

        when(vendaRepository.save(any(Venda.class)))
                .thenAnswer(invocation -> {

                    Venda venda = invocation.getArgument(0);

                    if (CHAVE_UUID.equals(
                            venda.getChaveIdempotencia()
                    )) {

                        venda.setId(25L);

                    } else {

                        venda.setId(26L);
                    }

                    return venda;
                });

        VendaRegistroResultadoDto primeiroResultado =
                vendaService.registrarVenda(
                        request,
                        CHAVE
                );

        VendaRegistroResultadoDto segundoResultado =
                vendaService.registrarVenda(
                        request,
                        SEGUNDA_CHAVE
                );

        assertTrue(primeiroResultado.novaVenda());

        assertTrue(segundoResultado.novaVenda());

        assertEquals(
                25L,
                primeiroResultado.venda().id()
        );

        assertEquals(
                26L,
                segundoResultado.venda().id()
        );

        assertNotEquals(
                primeiroResultado.venda().id(),
                segundoResultado.venda().id()
        );

        ArgumentCaptor<Venda> captor =
                ArgumentCaptor.forClass(Venda.class);

        verify(vendaRepository, times(2))
                .save(captor.capture());

        List<Venda> vendas =
                captor.getAllValues();

        assertEquals(
                CHAVE_UUID,
                vendas.get(0).getChaveIdempotencia()
        );

        assertEquals(
                SEGUNDA_CHAVE_UUID,
                vendas.get(1).getChaveIdempotencia()
        );

        assertEquals(
                vendas.get(0).getHashRequisicao(),
                vendas.get(1).getHashRequisicao()
        );

        verify(vendaIdempotenciaRepository)
                .bloquearChave(CHAVE_UUID);

        verify(vendaIdempotenciaRepository)
                .bloquearChave(SEGUNDA_CHAVE_UUID);

        verify(vendaRepository)
                .findByChaveIdempotencia(CHAVE_UUID);

        verify(vendaRepository)
                .findByChaveIdempotencia(SEGUNDA_CHAVE_UUID);

        verify(produtoRepository, times(2))
                .findByIdForUpdate(7L);

        verify(movimentacaoEstoqueService, times(2))
                .registrarMovimentacao(
                        any(MovimentacaoRequestDto.class)
                );
    }

    // ==========================================
    // CONFLITOS DE DADOS
    // ==========================================

    @Test
    void deveRejeitarMesmaChaveComQuantidadeDiferente() {

        VendaRequestDto requestAlterado =
                criarRequisicao(
                        7L,
                        3,
                        FormaPagamento.PIX,
                        "10.00",
                        BigDecimal.ZERO
                );

        verificarConflitoDeDados(requestAlterado);
    }

    @Test
    void deveRejeitarMesmaChaveComProdutoDiferente() {

        VendaRequestDto requestAlterado =
                criarRequisicao(
                        8L,
                        2,
                        FormaPagamento.PIX,
                        "10.00",
                        BigDecimal.ZERO
                );

        verificarConflitoDeDados(requestAlterado);
    }

    @Test
    void deveRejeitarMesmaChaveComDescontoDiferente() {

        VendaRequestDto requestAlterado =
                criarRequisicao(
                        7L,
                        2,
                        FormaPagamento.PIX,
                        "10.00",
                        new BigDecimal("2.00")
                );

        verificarConflitoDeDados(requestAlterado);
    }

    @Test
    void deveRejeitarMesmaChaveComFormaPagamentoDiferente() {

        VendaRequestDto requestAlterado =
                criarRequisicao(
                        7L,
                        2,
                        FormaPagamento.DINHEIRO,
                        "10.00",
                        BigDecimal.ZERO
                );

        verificarConflitoDeDados(requestAlterado);
    }

    @Test
    void deveRejeitarMesmaChaveComValorPagamentoDiferente() {

        VendaRequestDto requestAlterado =
                criarRequisicao(
                        7L,
                        2,
                        FormaPagamento.PIX,
                        "12.00",
                        BigDecimal.ZERO
                );

        verificarConflitoDeDados(requestAlterado);
    }

    // ==========================================
    // PROTEÇÃO ENTRE USUÁRIOS
    // ==========================================

    @Test
    void deveImpedirFuncionarioDeRecuperarVendaDoAdministrador() {

        VendaRequestDto request =
                criarRequisicaoPadrao();

        Venda vendaExistente =
                criarVendaExistente(request);

        Usuario funcionario =
                criarUsuario(
                        3L,
                        "Funcionário Teste",
                        PerfilUsuario.FUNCIONARIO
                );

        // Remove os stubs da autenticação inicial,
        // que não serão utilizados neste cenário.
        reset(usuarioRepository);

        autenticarUsuario(funcionario);

        verificarConflitoDeUsuario(
                vendaExistente,
                request
        );

        assertEquals(
                2L,
                vendaExistente.getUsuario().getId()
        );

        verify(usuarioRepository)
                .findById(3L);
    }

    @Test
    void devePriorizarConflitoDeUsuarioSobreConflitoDeDados() {

        Venda vendaExistente =
                criarVendaExistente(
                        criarRequisicaoPadrao()
                );

        Usuario funcionario =
                criarUsuario(
                        3L,
                        "Funcionário Teste",
                        PerfilUsuario.FUNCIONARIO
                );

        reset(usuarioRepository);

        autenticarUsuario(funcionario);

        VendaRequestDto requestAlterado =
                criarRequisicao(
                        7L,
                        3,
                        FormaPagamento.PIX,
                        "15.00",
                        BigDecimal.ZERO
                );

        verificarConflitoDeUsuario(
                vendaExistente,
                requestAlterado
        );

        assertEquals(
                2L,
                vendaExistente.getUsuario().getId()
        );
    }

    @Test
    void deveImpedirAdministradorDeRecuperarVendaDeFuncionario() {

        VendaRequestDto request =
                criarRequisicaoPadrao();

        Venda vendaExistente =
                criarVendaExistente(request);

        Usuario funcionario =
                criarUsuario(
                        3L,
                        "Funcionário Teste",
                        PerfilUsuario.FUNCIONARIO
                );

        vendaExistente.setUsuario(funcionario);

        verificarConflitoDeUsuario(
                vendaExistente,
                request
        );

        assertEquals(
                3L,
                vendaExistente.getUsuario().getId()
        );

        verify(usuarioRepository)
                .findById(2L);
    }

    // ==========================================
    // REJEIÇÕES ANTES DO BLOQUEIO
    // ==========================================

    @Test
    void deveRejeitarChaveNulaAntesDoBloqueio() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> vendaService.registrarVenda(
                                criarRequisicaoPadrao(),
                                null
                        )
                );

        assertEquals(
                "A chave de idempotência é obrigatória.",
                exception.getMessage()
        );

        verificarRejeicaoAntesDoBloqueio();
    }

    @Test
    void deveRejeitarChaveInvalidaAntesDoBloqueio() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> vendaService.registrarVenda(
                                criarRequisicaoPadrao(),
                                "chave-invalida"
                        )
                );

        assertEquals(
                "A chave de idempotência deve ser um UUID válido.",
                exception.getMessage()
        );

        verificarRejeicaoAntesDoBloqueio();
    }

    @Test
    void deveRejeitarPrecisaoMonetariaInvalidaAntesDoBloqueio() {

        VendaRequestDto requestInvalido =
                criarRequisicao(
                        7L,
                        2,
                        FormaPagamento.PIX,
                        "10.001",
                        BigDecimal.ZERO
                );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> vendaService.registrarVenda(
                                requestInvalido,
                                CHAVE
                        )
                );

        assertEquals(
                "Valor monetário possui precisão inválida.",
                exception.getMessage()
        );

        verificarRejeicaoAntesDoBloqueio();
    }

    // ==========================================
    // FALHA NO BLOQUEIO
    // ==========================================

    @Test
    void deveInterromperRegistroQuandoBloqueioFalhar() {

        IllegalStateException falhaBloqueio =
                new IllegalStateException(
                        "Falha simulada ao adquirir bloqueio."
                );

        doThrow(falhaBloqueio)
                .when(vendaIdempotenciaRepository)
                .bloquearChave(CHAVE_UUID);

        IllegalStateException exception =
                assertThrows(
                        IllegalStateException.class,
                        () -> vendaService.registrarVenda(
                                criarRequisicaoPadrao(),
                                CHAVE
                        )
                );

        assertSame(
                falhaBloqueio,
                exception
        );

        verify(vendaIdempotenciaRepository)
                .bloquearChave(CHAVE_UUID);

        verifyNoInteractions(
                vendaRepository,
                produtoRepository,
                movimentacaoEstoqueService
        );
    }
}