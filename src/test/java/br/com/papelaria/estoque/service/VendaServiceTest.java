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
}