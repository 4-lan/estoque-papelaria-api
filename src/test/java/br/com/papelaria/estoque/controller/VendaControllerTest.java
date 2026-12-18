package br.com.papelaria.estoque.controller;

import br.com.papelaria.estoque.dto.request.VendaRequestDto;
import br.com.papelaria.estoque.dto.response.VendaRegistroResultadoDto;
import br.com.papelaria.estoque.dto.response.VendaResponseDto;
import br.com.papelaria.estoque.entity.enums.StatusVenda;
import br.com.papelaria.estoque.exception.ConflictException;
import br.com.papelaria.estoque.exception.GlobalExceptionHandler;
import br.com.papelaria.estoque.service.ResumoVendaService;
import br.com.papelaria.estoque.service.VendaService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class VendaControllerTest {

    private static final String ENDPOINT = "/vendas";

    private static final String HEADER_IDEMPOTENCIA =
            "Idempotency-Key";

    private static final String CHAVE =
            "550e8400-e29b-41d4-a716-446655440000";

    private static final String MENSAGEM_CONFLITO_DADOS =
            "A chave de idempotência já foi utilizada com dados diferentes.";

    private static final String MENSAGEM_CONFLITO_USUARIO =
            "A chave de idempotência já está em utilização.";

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

    @Mock
    private VendaService vendaService;

    @Mock
    private ResumoVendaService resumoVendaService;

    private MockMvc mockMvc;

    @BeforeEach
    void configurarMockMvc() {

        VendaController controller =
                new VendaController(
                        vendaService,
                        resumoVendaService
                );

        LocalValidatorFactoryBean validator =
                new LocalValidatorFactoryBean();

        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(
                        new GlobalExceptionHandler()
                )
                .setValidator(validator)
                .build();
    }

    // ==========================================
    // MÉTODOS AUXILIARES
    // ==========================================

    private VendaResponseDto criarVendaResponse(
            StatusVenda status
    ) {

        boolean cancelada =
                status == StatusVenda.CANCELADA;

        return new VendaResponseDto(
                25L,
                2L,
                "Administrador",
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
                        ? 2L
                        : null,
                List.of(),
                List.of()
        );
    }

    private ResultActions enviarVenda(
            String chave,
            String json
    ) throws Exception {

        return mockMvc.perform(
                post(ENDPOINT)
                        .header(
                                HEADER_IDEMPOTENCIA,
                                chave
                        )
                        .contentType(
                                MediaType.APPLICATION_JSON
                        )
                        .content(json)
        );
    }

    private void verificarChamadaDoService(
            String chave
    ) {

        ArgumentCaptor<VendaRequestDto> captor =
                ArgumentCaptor.forClass(
                        VendaRequestDto.class
                );

        verify(vendaService)
                .registrarVenda(
                        captor.capture(),
                        eq(chave)
                );

        VendaRequestDto request =
                captor.getValue();

        assertEquals(1, request.itens().size());

        assertEquals(
                7L,
                request.itens().get(0).produtoId()
        );

        assertEquals(
                2,
                request.itens().get(0).quantidade()
        );

        assertEquals(
                0,
                request.desconto()
                        .compareTo(BigDecimal.ZERO)
        );

        assertEquals(
                1,
                request.pagamentos().size()
        );

        assertEquals(
                "PIX",
                request.pagamentos()
                        .get(0)
                        .formaPagamento()
                        .name()
        );

        assertEquals(
                0,
                request.pagamentos()
                        .get(0)
                        .valor()
                        .compareTo(
                                new BigDecimal("10.00")
                        )
        );

        verifyNoMoreInteractions(vendaService);

        verifyNoInteractions(resumoVendaService);
    }

    private void verificarAusenciaDeChamadas() {

        verifyNoInteractions(
                vendaService,
                resumoVendaService
        );
    }

    // ==========================================
    // REGISTRO DE NOVA VENDA
    // ==========================================

    @Test
    void deveRetornar201AoRegistrarNovaVenda()
            throws Exception {

        VendaResponseDto venda =
                criarVendaResponse(
                        StatusVenda.CONCLUIDA
                );

        when(vendaService.registrarVenda(
                any(VendaRequestDto.class),
                eq(CHAVE)
        )).thenReturn(
                VendaRegistroResultadoDto.criada(venda)
        );

        enviarVenda(CHAVE, JSON_VALIDO)
                .andExpect(status().isCreated())
                .andExpect(content()
                        .contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        ))
                .andExpect(jsonPath("$.id")
                        .value(25))
                .andExpect(jsonPath("$.usuarioId")
                        .value(2))
                .andExpect(jsonPath("$.valorTotal")
                        .value(10.00))
                .andExpect(jsonPath("$.status")
                        .value("CONCLUIDA"))
                .andExpect(jsonPath("$.novaVenda")
                        .doesNotExist())
                .andExpect(jsonPath("$.chaveIdempotencia")
                        .doesNotExist())
                .andExpect(jsonPath("$.hashRequisicao")
                        .doesNotExist());

        verificarChamadaDoService(CHAVE);
    }

    // ==========================================
    // RECUPERAÇÃO IDEMPOTENTE
    // ==========================================

    @Test
    void deveRetornar200AoRecuperarVendaExistente()
            throws Exception {

        VendaResponseDto venda =
                criarVendaResponse(
                        StatusVenda.CONCLUIDA
                );

        when(vendaService.registrarVenda(
                any(VendaRequestDto.class),
                eq(CHAVE)
        )).thenReturn(
                VendaRegistroResultadoDto.recuperada(venda)
        );

        enviarVenda(CHAVE, JSON_VALIDO)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(25))
                .andExpect(jsonPath("$.usuarioId")
                        .value(2))
                .andExpect(jsonPath("$.valorTotal")
                        .value(10.00))
                .andExpect(jsonPath("$.status")
                        .value("CONCLUIDA"))
                .andExpect(jsonPath("$.novaVenda")
                        .doesNotExist())
                .andExpect(jsonPath("$.chaveIdempotencia")
                        .doesNotExist())
                .andExpect(jsonPath("$.hashRequisicao")
                        .doesNotExist());

        verificarChamadaDoService(CHAVE);
    }

    @Test
    void deveRetornar200AoRecuperarVendaCancelada()
            throws Exception {

        VendaResponseDto venda =
                criarVendaResponse(
                        StatusVenda.CANCELADA
                );

        when(vendaService.registrarVenda(
                any(VendaRequestDto.class),
                eq(CHAVE)
        )).thenReturn(
                VendaRegistroResultadoDto.recuperada(venda)
        );

        enviarVenda(CHAVE, JSON_VALIDO)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(25))
                .andExpect(jsonPath("$.status")
                        .value("CANCELADA"))
                .andExpect(jsonPath("$.motivoCancelamento")
                        .value("Cancelamento de teste."))
                .andExpect(jsonPath("$.canceladoPorId")
                        .value(2))
                .andExpect(jsonPath("$.dataHoraCancelamento")
                        .exists());

        verificarChamadaDoService(CHAVE);
    }

    // ==========================================
    // VALIDAÇÃO DO CABEÇALHO
    // ==========================================

    @Test
    void deveRetornar400QuandoCabecalhoEstiverAusente()
            throws Exception {

        mockMvc.perform(
                        post(ENDPOINT)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(JSON_VALIDO)
                )
                .andExpect(status().isBadRequest());

        verificarAusenciaDeChamadas();
    }

    @Test
    void deveRetornar400QuandoChaveEstiverVazia()
            throws Exception {

        when(vendaService.registrarVenda(
                any(VendaRequestDto.class),
                eq("")
        )).thenThrow(
                new IllegalArgumentException(
                        "A chave de idempotência é obrigatória."
                )
        );

        enviarVenda("", JSON_VALIDO)
                .andExpect(status().isBadRequest())
                .andExpect(content().string(
                        "A chave de idempotência é obrigatória."
                ));

        verificarChamadaDoService("");
    }

    @Test
    void deveRetornar400QuandoChaveForInvalida()
            throws Exception {

        String chaveInvalida =
                "chave-invalida";

        when(vendaService.registrarVenda(
                any(VendaRequestDto.class),
                eq(chaveInvalida)
        )).thenThrow(
                new IllegalArgumentException(
                        "A chave de idempotência deve ser um UUID válido."
                )
        );

        enviarVenda(chaveInvalida, JSON_VALIDO)
                .andExpect(status().isBadRequest())
                .andExpect(content().string(
                        "A chave de idempotência deve ser um UUID válido."
                ));

        verificarChamadaDoService(chaveInvalida);
    }

    // ==========================================
    // VALIDAÇÃO DO CORPO DA REQUISIÇÃO
    // ==========================================

    @Test
    void deveRetornar400QuandoCorpoEstiverAusente()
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
                )
                .andExpect(status().isBadRequest());

        verificarAusenciaDeChamadas();
    }

    @Test
    void deveRetornar400QuandoJsonEstiverMalformado()
            throws Exception {

        String jsonInvalido =
                "{\"itens\": [";

        enviarVenda(CHAVE, jsonInvalido)
                .andExpect(status().isBadRequest());

        verificarAusenciaDeChamadas();
    }

    @Test
    void deveRetornar400QuandoListaDeItensEstiverVazia()
            throws Exception {

        String jsonInvalido = """
                {
                    "itens": [],
                    "desconto": 0,
                    "pagamentos": [
                        {
                            "formaPagamento": "PIX",
                            "valor": 10.00
                        }
                    ]
                }
                """;

        enviarVenda(CHAVE, jsonInvalido)
                .andExpect(status().isBadRequest());

        verificarAusenciaDeChamadas();
    }

    @Test
    void deveRetornar400QuandoQuantidadeForInvalida()
            throws Exception {

        String jsonInvalido = """
                {
                    "itens": [
                        {
                            "produtoId": 7,
                            "quantidade": 0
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

        enviarVenda(CHAVE, jsonInvalido)
                .andExpect(status().isBadRequest());

        verificarAusenciaDeChamadas();
    }

    @Test
    void deveRetornar400QuandoListaDePagamentosEstiverVazia()
            throws Exception {

        String jsonInvalido = """
                {
                    "itens": [
                        {
                            "produtoId": 7,
                            "quantidade": 2
                        }
                    ],
                    "desconto": 0,
                    "pagamentos": []
                }
                """;

        enviarVenda(CHAVE, jsonInvalido)
                .andExpect(status().isBadRequest());

        verificarAusenciaDeChamadas();
    }

    @Test
    void deveRetornar400QuandoValorPagamentoForInvalido()
            throws Exception {

        String jsonInvalido = """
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
                            "valor": 0
                        }
                    ]
                }
                """;

        enviarVenda(CHAVE, jsonInvalido)
                .andExpect(status().isBadRequest());

        verificarAusenciaDeChamadas();
    }

    // ==========================================
    // CONFLITOS DE IDEMPOTÊNCIA
    // ==========================================

    @Test
    void deveRetornar409QuandoChavePossuirDadosDiferentes()
            throws Exception {

        when(vendaService.registrarVenda(
                any(VendaRequestDto.class),
                eq(CHAVE)
        )).thenThrow(
                new ConflictException(
                        MENSAGEM_CONFLITO_DADOS
                )
        );

        enviarVenda(CHAVE, JSON_VALIDO)
                .andExpect(status().isConflict())
                .andExpect(content().string(
                        MENSAGEM_CONFLITO_DADOS
                ));

        verificarChamadaDoService(CHAVE);
    }

    @Test
    void deveRetornar409QuandoChavePertencerAOutroUsuario()
            throws Exception {

        when(vendaService.registrarVenda(
                any(VendaRequestDto.class),
                eq(CHAVE)
        )).thenThrow(
                new ConflictException(
                        MENSAGEM_CONFLITO_USUARIO
                )
        );

        enviarVenda(CHAVE, JSON_VALIDO)
                .andExpect(status().isConflict())
                .andExpect(content().string(
                        MENSAGEM_CONFLITO_USUARIO
                ));

        verificarChamadaDoService(CHAVE);
    }

    // ==========================================
    // PROTEÇÃO CONTRA FALHAS DE INTEGRIDADE
    // ==========================================

    @Test
    void deveRetornar409QuandoOcorrerViolacaoDeUnicidade()
            throws Exception {

        SQLException causa =
                new SQLException(
                        "Violação simulada de unicidade.",
                        "23505"
                );

        DataIntegrityViolationException exception =
                new DataIntegrityViolationException(
                        "Falha simulada na persistência.",
                        causa
                );

        when(vendaService.registrarVenda(
                any(VendaRequestDto.class),
                eq(CHAVE)
        )).thenThrow(exception);

        enviarVenda(CHAVE, JSON_VALIDO)
                .andExpect(status().isConflict())
                .andExpect(content().string(
                        "Já existe um registro com os dados informados."
                ));

        verificarChamadaDoService(CHAVE);
    }

    @Test
    void deveRetornar500SemExporDetalhesInternosDoBanco()
            throws Exception {

        SQLException causa =
                new SQLException(
                        "Detalhes internos simulados do banco.",
                        "23514"
                );

        DataIntegrityViolationException exception =
                new DataIntegrityViolationException(
                        "Falha simulada na persistência.",
                        causa
                );

        when(vendaService.registrarVenda(
                any(VendaRequestDto.class),
                eq(CHAVE)
        )).thenThrow(exception);

        enviarVenda(CHAVE, JSON_VALIDO)
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(
                        "Não foi possível concluir a operação."
                ));

        verificarChamadaDoService(CHAVE);
    }
}