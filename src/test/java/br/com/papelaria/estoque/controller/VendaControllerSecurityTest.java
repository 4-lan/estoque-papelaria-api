package br.com.papelaria.estoque.controller;

import br.com.papelaria.estoque.config.JWTUserData;
import br.com.papelaria.estoque.config.SecurityConfig;
import br.com.papelaria.estoque.config.SecurityFilter;
import br.com.papelaria.estoque.config.TokenService;
import br.com.papelaria.estoque.config.UsuarioDetails;
import br.com.papelaria.estoque.dto.request.VendaRequestDto;
import br.com.papelaria.estoque.dto.response.VendaRegistroResultadoDto;
import br.com.papelaria.estoque.dto.response.VendaResponseDto;
import br.com.papelaria.estoque.entity.Usuario;
import br.com.papelaria.estoque.entity.enums.PerfilUsuario;
import br.com.papelaria.estoque.entity.enums.StatusVenda;
import br.com.papelaria.estoque.exception.ConflictException;
import br.com.papelaria.estoque.exception.GlobalExceptionHandler;
import br.com.papelaria.estoque.repository.UsuarioRepository;
import br.com.papelaria.estoque.service.ResumoVendaService;
import br.com.papelaria.estoque.service.UsuarioService;
import br.com.papelaria.estoque.service.VendaService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = VendaController.class)
@Import({
        SecurityConfig.class,
        SecurityFilter.class,
        GlobalExceptionHandler.class
})
class VendaControllerSecurityTest {

    private static final String ENDPOINT = "/vendas";

    private static final String HEADER_IDEMPOTENCIA =
            "Idempotency-Key";

    private static final String CHAVE =
            "550e8400-e29b-41d4-a716-446655440000";

    private static final String TOKEN_ADMIN =
            "token-admin-teste";

    private static final String TOKEN_FUNCIONARIO =
            "token-funcionario-teste";

    private static final String TOKEN_INVALIDO =
            "token-invalido-teste";

    private static final Long VERSAO_TOKEN = 0L;

    private static final LocalDateTime DATA_VENDA =
            LocalDateTime.of(2026, 12, 17, 14, 30);

    private static final String JSON_VALIDO = """
            {
                "itens": [
                    {
                        "produtoId": 7,
                        "quantidade": 2
                    }
                ],
                "desconto": 0,
                "pagamentos": [
                    {
                        "formaPagamento": "PIX",
                        "valor": 10.00
                    }
                ]
            }
            """;

    private static final String JSON_CANCELAMENTO = """
            {
                "motivo": "Cancelamento de teste."
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VendaService vendaService;

    @MockitoBean
    private ResumoVendaService resumoVendaService;

    @MockitoBean
    private UsuarioService usuarioService;

    @MockitoBean
    private TokenService tokenService;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    private Usuario administrador;

    private Usuario funcionario;

    @BeforeEach
    void configurarUsuarios() {

        administrador = criarUsuario(
                2L,
                "Administrador",
                "admin.teste",
                PerfilUsuario.ADMIN
        );

        funcionario = criarUsuario(
                3L,
                "Funcionário Teste",
                "funcionario.teste",
                PerfilUsuario.FUNCIONARIO
        );
    }

    // ==========================================
    // MÉTODOS AUXILIARES
    // ==========================================

    private Usuario criarUsuario(
            Long id,
            String nome,
            String username,
            PerfilUsuario perfil
    ) {

        return Usuario.builder()
                .id(id)
                .nome(nome)
                .username(username)
                .senha("senha-ficticia-de-teste")
                .perfil(perfil)
                .ativo(true)
                .versaoToken(VERSAO_TOKEN)
                .build();
    }

    private void configurarToken(
            String token,
            Usuario usuario,
            Long versaoToken
    ) {

        JWTUserData dadosToken =
                new JWTUserData(
                        usuario.getId(),
                        versaoToken
                );

        when(tokenService.verifyToken(token))
                .thenReturn(Optional.of(dadosToken));

        when(usuarioRepository.findById(
                usuario.getId()
        )).thenReturn(Optional.of(usuario));
    }

    private VendaResponseDto criarVendaResponse(
            Usuario usuario,
            StatusVenda status
    ) {

        boolean cancelada =
                status == StatusVenda.CANCELADA;

        return new VendaResponseDto(
                25L,
                usuario.getId(),
                usuario.getNome(),
                DATA_VENDA,
                new BigDecimal("10.00"),
                BigDecimal.ZERO,
                new BigDecimal("10.00"),
                new BigDecimal("10.00"),
                BigDecimal.ZERO,
                status,
                cancelada
                        ? DATA_VENDA.plusHours(1)
                        : null,
                cancelada
                        ? "Cancelamento de teste."
                        : null,
                cancelada
                        ? administrador.getId()
                        : null,
                List.of(),
                List.of()
        );
    }

    private ResultActions enviarVenda(
            String token
    ) throws Exception {

        return mockMvc.perform(
                post(ENDPOINT)
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
                        .header(
                                HEADER_IDEMPOTENCIA,
                                CHAVE
                        )
                        .contentType(
                                MediaType.APPLICATION_JSON
                        )
                        .content(JSON_VALIDO)
        );
    }

    private void verificarAusenciaDeOperacoes() {

        verifyNoInteractions(
                vendaService,
                resumoVendaService
        );
    }

    private void verificarUsuarioAutenticado(
            Usuario usuarioEsperado
    ) {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        assertNotNull(authentication);

        assertTrue(authentication.isAuthenticated());

        UsuarioDetails principal =
                assertInstanceOf(
                        UsuarioDetails.class,
                        authentication.getPrincipal()
                );

        assertEquals(
                usuarioEsperado.getId(),
                principal.getId()
        );

        assertEquals(
                usuarioEsperado.getPerfil(),
                principal.getPerfil()
        );

        assertEquals(
                usuarioEsperado.getVersaoToken(),
                principal.getVersaoToken()
        );

        assertNull(principal.getPassword());

        assertTrue(
                authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                authority.getAuthority().equals(
                                        "ROLE_" +
                                                usuarioEsperado
                                                        .getPerfil()
                                                        .name()
                                )
                        )
        );
    }

    private void configurarResultadoVenda(
            Usuario usuario,
            StatusVenda status,
            boolean novaVenda
    ) {

        VendaResponseDto venda =
                criarVendaResponse(usuario, status);

        VendaRegistroResultadoDto resultado =
                novaVenda
                        ? VendaRegistroResultadoDto.criada(venda)
                        : VendaRegistroResultadoDto.recuperada(venda);

        when(vendaService.registrarVenda(
                any(VendaRequestDto.class),
                eq(CHAVE)
        )).thenAnswer(invocation -> {

            verificarUsuarioAutenticado(usuario);

            return resultado;
        });
    }

    private void verificarRegistro(
            String token,
            Usuario usuario
    ) {

        verify(tokenService)
                .verifyToken(token);

        verify(usuarioRepository)
                .findById(usuario.getId());

        verify(vendaService)
                .registrarVenda(
                        any(VendaRequestDto.class),
                        eq(CHAVE)
                );

        verifyNoMoreInteractions(vendaService);

        verifyNoInteractions(resumoVendaService);
    }

    // ==========================================
    // AUTENTICAÇÃO
    // ==========================================

    @Test
    void deveRetornar401QuandoTokenEstiverAusente()
            throws Exception {

        mockMvc.perform(
                        post(ENDPOINT)
                                .header(
                                        HEADER_IDEMPOTENCIA,
                                        CHAVE
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(JSON_VALIDO)
                )
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(
                        "Não autenticado."
                ));

        verifyNoInteractions(
                tokenService,
                usuarioRepository
        );

        verificarAusenciaDeOperacoes();
    }

    @Test
    void deveRetornar401QuandoTokenForInvalido()
            throws Exception {

        when(tokenService.verifyToken(TOKEN_INVALIDO))
                .thenReturn(Optional.empty());

        enviarVenda(TOKEN_INVALIDO)
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(
                        "Não autenticado."
                ));

        verify(tokenService)
                .verifyToken(TOKEN_INVALIDO);

        verifyNoInteractions(usuarioRepository);

        verificarAusenciaDeOperacoes();
    }

    @Test
    void deveRetornar401QuandoUsuarioNaoExistir()
            throws Exception {

        JWTUserData dadosToken =
                new JWTUserData(999L, VERSAO_TOKEN);

        when(tokenService.verifyToken(TOKEN_FUNCIONARIO))
                .thenReturn(Optional.of(dadosToken));

        when(usuarioRepository.findById(999L))
                .thenReturn(Optional.empty());

        enviarVenda(TOKEN_FUNCIONARIO)
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(
                        "Não autenticado."
                ));

        verify(tokenService)
                .verifyToken(TOKEN_FUNCIONARIO);

        verify(usuarioRepository)
                .findById(999L);

        verificarAusenciaDeOperacoes();
    }

    @Test
    void deveRetornar401QuandoUsuarioEstiverInativo()
            throws Exception {

        funcionario.setAtivo(false);

        configurarToken(
                TOKEN_FUNCIONARIO,
                funcionario,
                VERSAO_TOKEN
        );

        enviarVenda(TOKEN_FUNCIONARIO)
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(
                        "Não autenticado."
                ));

        verify(usuarioRepository)
                .findById(funcionario.getId());

        verificarAusenciaDeOperacoes();
    }

    @Test
    void deveRetornar401QuandoVersaoDoTokenEstiverDesatualizada()
            throws Exception {

        funcionario.setVersaoToken(1L);

        configurarToken(
                TOKEN_FUNCIONARIO,
                funcionario,
                0L
        );

        enviarVenda(TOKEN_FUNCIONARIO)
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(
                        "Não autenticado."
                ));

        verify(usuarioRepository)
                .findById(funcionario.getId());

        verificarAusenciaDeOperacoes();
    }

    @Test
    void deveRetornar401QuandoAuthorizationForIncorreto()
            throws Exception {

        mockMvc.perform(
                        post(ENDPOINT)
                                .header(
                                        "Authorization",
                                        TOKEN_ADMIN
                                )
                                .header(
                                        HEADER_IDEMPOTENCIA,
                                        CHAVE
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(JSON_VALIDO)
                )
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(
                        "Não autenticado."
                ));

        verifyNoInteractions(
                tokenService,
                usuarioRepository
        );

        verificarAusenciaDeOperacoes();
    }

    // ==========================================
    // REGISTRO AUTENTICADO
    // ==========================================

    @Test
    void devePermitirAdministradorRegistrarVenda()
            throws Exception {

        configurarToken(
                TOKEN_ADMIN,
                administrador,
                VERSAO_TOKEN
        );

        configurarResultadoVenda(
                administrador,
                StatusVenda.CONCLUIDA,
                true
        );

        enviarVenda(TOKEN_ADMIN)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(25))
                .andExpect(jsonPath("$.usuarioId").value(2))
                .andExpect(jsonPath("$.status")
                        .value("CONCLUIDA"));

        verificarRegistro(
                TOKEN_ADMIN,
                administrador
        );
    }

    @Test
    void devePermitirFuncionarioRegistrarVenda()
            throws Exception {

        configurarToken(
                TOKEN_FUNCIONARIO,
                funcionario,
                VERSAO_TOKEN
        );

        configurarResultadoVenda(
                funcionario,
                StatusVenda.CONCLUIDA,
                true
        );

        enviarVenda(TOKEN_FUNCIONARIO)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(25))
                .andExpect(jsonPath("$.usuarioId").value(3))
                .andExpect(jsonPath("$.status")
                        .value("CONCLUIDA"));

        verificarRegistro(
                TOKEN_FUNCIONARIO,
                funcionario
        );
    }

    // ==========================================
    // RECUPERAÇÃO AUTENTICADA
    // ==========================================

    @Test
    void devePermitirAdministradorRecuperarVenda()
            throws Exception {

        configurarToken(
                TOKEN_ADMIN,
                administrador,
                VERSAO_TOKEN
        );

        configurarResultadoVenda(
                administrador,
                StatusVenda.CONCLUIDA,
                false
        );

        enviarVenda(TOKEN_ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(25))
                .andExpect(jsonPath("$.usuarioId").value(2))
                .andExpect(jsonPath("$.status")
                        .value("CONCLUIDA"))
                .andExpect(jsonPath("$.hashRequisicao")
                        .doesNotExist())
                .andExpect(jsonPath("$.chaveIdempotencia")
                        .doesNotExist());

        verificarRegistro(
                TOKEN_ADMIN,
                administrador
        );
    }

    @Test
    void devePermitirFuncionarioRecuperarVenda()
            throws Exception {

        configurarToken(
                TOKEN_FUNCIONARIO,
                funcionario,
                VERSAO_TOKEN
        );

        configurarResultadoVenda(
                funcionario,
                StatusVenda.CONCLUIDA,
                false
        );

        enviarVenda(TOKEN_FUNCIONARIO)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(25))
                .andExpect(jsonPath("$.usuarioId").value(3))
                .andExpect(jsonPath("$.status")
                        .value("CONCLUIDA"))
                .andExpect(jsonPath("$.hashRequisicao")
                        .doesNotExist())
                .andExpect(jsonPath("$.chaveIdempotencia")
                        .doesNotExist());

        verificarRegistro(
                TOKEN_FUNCIONARIO,
                funcionario
        );
    }

    @Test
    void devePermitirFuncionarioRecuperarVendaCancelada()
            throws Exception {

        configurarToken(
                TOKEN_FUNCIONARIO,
                funcionario,
                VERSAO_TOKEN
        );

        configurarResultadoVenda(
                funcionario,
                StatusVenda.CANCELADA,
                false
        );

        enviarVenda(TOKEN_FUNCIONARIO)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(25))
                .andExpect(jsonPath("$.usuarioId").value(3))
                .andExpect(jsonPath("$.status")
                        .value("CANCELADA"))
                .andExpect(jsonPath("$.canceladoPorId")
                        .value(2))
                .andExpect(jsonPath("$.motivoCancelamento")
                        .value("Cancelamento de teste."));

        verificarRegistro(
                TOKEN_FUNCIONARIO,
                funcionario
        );
    }

    // ==========================================
    // RESTRIÇÕES ADMINISTRATIVAS
    // ==========================================

    @Test
    void deveImpedirFuncionarioDeConsultarHistorico()
            throws Exception {

        configurarToken(
                TOKEN_FUNCIONARIO,
                funcionario,
                VERSAO_TOKEN
        );

        mockMvc.perform(
                        get(ENDPOINT)
                                .header(
                                        "Authorization",
                                        "Bearer " + TOKEN_FUNCIONARIO
                                )
                                .param("page", "0")
                                .param("size", "10")
                )
                .andExpect(status().isForbidden())
                .andExpect(content().string(
                        "Acesso negado."
                ));

        verificarAusenciaDeOperacoes();
    }

    @Test
    void deveImpedirFuncionarioDeConsultarVendaPorId()
            throws Exception {

        configurarToken(
                TOKEN_FUNCIONARIO,
                funcionario,
                VERSAO_TOKEN
        );

        mockMvc.perform(
                        get(ENDPOINT + "/25")
                                .header(
                                        "Authorization",
                                        "Bearer " + TOKEN_FUNCIONARIO
                                )
                )
                .andExpect(status().isForbidden())
                .andExpect(content().string(
                        "Acesso negado."
                ));

        verificarAusenciaDeOperacoes();
    }

    @Test
    void deveImpedirFuncionarioDeCancelarVenda()
            throws Exception {

        configurarToken(
                TOKEN_FUNCIONARIO,
                funcionario,
                VERSAO_TOKEN
        );

        mockMvc.perform(
                        patch(ENDPOINT + "/25/cancelar")
                                .header(
                                        "Authorization",
                                        "Bearer " + TOKEN_FUNCIONARIO
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(JSON_CANCELAMENTO)
                )
                .andExpect(status().isForbidden())
                .andExpect(content().string(
                        "Acesso negado."
                ));

        verificarAusenciaDeOperacoes();
    }

    // ==========================================
    // IDEMPOTÊNCIA COM SEGURANÇA
    // ==========================================

    @Test
    void deveRetornar400QuandoUsuarioAutenticadoNaoEnviarChave()
            throws Exception {

        configurarToken(
                TOKEN_ADMIN,
                administrador,
                VERSAO_TOKEN
        );

        mockMvc.perform(
                        post(ENDPOINT)
                                .header(
                                        "Authorization",
                                        "Bearer " + TOKEN_ADMIN
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(JSON_VALIDO)
                )
                .andExpect(status().isBadRequest());

        verify(tokenService)
                .verifyToken(TOKEN_ADMIN);

        verify(usuarioRepository)
                .findById(administrador.getId());

        verificarAusenciaDeOperacoes();
    }

    @Test
    void deveRetornar409QuandoChavePertencerAOutroUsuario()
            throws Exception {

        configurarToken(
                TOKEN_FUNCIONARIO,
                funcionario,
                VERSAO_TOKEN
        );

        when(vendaService.registrarVenda(
                any(VendaRequestDto.class),
                eq(CHAVE)
        )).thenAnswer(invocation -> {

            verificarUsuarioAutenticado(funcionario);

            throw new ConflictException(
                    "A chave de idempotência já está em utilização."
            );
        });

        enviarVenda(TOKEN_FUNCIONARIO)
                .andExpect(status().isConflict())
                .andExpect(content().string(
                        "A chave de idempotência já está em utilização."
                ));

        verificarRegistro(
                TOKEN_FUNCIONARIO,
                funcionario
        );
    }
}