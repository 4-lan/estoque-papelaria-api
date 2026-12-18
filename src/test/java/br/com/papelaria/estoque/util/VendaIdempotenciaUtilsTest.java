package br.com.papelaria.estoque.util;

import br.com.papelaria.estoque.dto.request.ItemVendaRequestDto;
import br.com.papelaria.estoque.dto.request.PagamentoVendaRequestDto;
import br.com.papelaria.estoque.dto.request.VendaRequestDto;
import br.com.papelaria.estoque.entity.enums.FormaPagamento;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class VendaIdempotenciaUtilsTest {

    private static final String CHAVE_VALIDA =
            "550e8400-e29b-41d4-a716-446655440000";

    private static final String HASH_REFERENCIA =
            "60571e1eb60a6a5b6459f0fec22f510a893842afd202495f817e29093a5b841c";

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

    // ==========================================
    // VALIDAÇÃO DA CHAVE DE IDEMPOTÊNCIA
    // ==========================================

    @Test
    void deveValidarChaveUuidValida() {

        UUID resultado =
                VendaIdempotenciaUtils.validarChave(
                        CHAVE_VALIDA
                );

        assertNotNull(resultado);

        assertEquals(
                UUID.fromString(CHAVE_VALIDA),
                resultado
        );
    }

    @Test
    void deveAceitarUuidComLetrasMaiusculas() {

        UUID resultado =
                VendaIdempotenciaUtils.validarChave(
                        "550E8400-E29B-41D4-A716-446655440000"
                );

        assertEquals(
                UUID.fromString(CHAVE_VALIDA),
                resultado
        );
    }

    @Test
    void deveRejeitarChaveNula() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> VendaIdempotenciaUtils
                                .validarChave(null)
                );

        assertEquals(
                "A chave de idempotência é obrigatória.",
                exception.getMessage()
        );
    }

    @Test
    void deveRejeitarChaveVazia() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> VendaIdempotenciaUtils
                                .validarChave("")
                );

        assertEquals(
                "A chave de idempotência é obrigatória.",
                exception.getMessage()
        );
    }

    @Test
    void deveRejeitarChaveEmBranco() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> VendaIdempotenciaUtils
                                .validarChave("   ")
                );

        assertEquals(
                "A chave de idempotência é obrigatória.",
                exception.getMessage()
        );
    }

    @Test
    void deveRejeitarChaveInvalida() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> VendaIdempotenciaUtils
                                .validarChave("venda-teste-invalida")
                );

        assertEquals(
                "A chave de idempotência deve ser um UUID válido.",
                exception.getMessage()
        );
    }

    @Test
    void deveRejeitarUuidIncompleto() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> VendaIdempotenciaUtils
                                .validarChave(
                                        "550e8400-e29b-41d4-a716"
                                )
                );

        assertEquals(
                "A chave de idempotência deve ser um UUID válido.",
                exception.getMessage()
        );
    }

    @Test
    void deveRejeitarUuidComCaracteresInvalidos() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> VendaIdempotenciaUtils
                                .validarChave(
                                        "550e8400-e29b-41d4-a716-44665544000Z"
                                )
                );

        assertEquals(
                "A chave de idempotência deve ser um UUID válido.",
                exception.getMessage()
        );
    }

    @Test
    void deveRejeitarUuidAbreviado() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> VendaIdempotenciaUtils
                                .validarChave("1-1-1-1-1")
                );

        assertEquals(
                "A chave de idempotência deve ser um UUID válido.",
                exception.getMessage()
        );
    }

    @Test
    void deveRejeitarUuidComEspacosNasExtremidades() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> VendaIdempotenciaUtils
                                .validarChave(
                                        " " + CHAVE_VALIDA + " "
                                )
                );

        assertEquals(
                "A chave de idempotência deve ser um UUID válido.",
                exception.getMessage()
        );
    }

    // ==========================================
    // GERAÇÃO DO HASH
    // ==========================================

    @Test
    void deveGerarHashSha256Com64CaracteresHexadecimais() {

        String hash =
                VendaIdempotenciaUtils.calcularHash(
                        criarRequisicaoPadrao()
                );

        assertNotNull(hash);

        assertEquals(64, hash.length());

        assertTrue(
                hash.matches("[0-9a-f]{64}")
        );
    }

    @Test
    void deveGerarMesmoHashParaRequisicoesIdenticas() {

        VendaRequestDto primeiraRequisicao =
                criarRequisicaoPadrao();

        VendaRequestDto segundaRequisicao =
                criarRequisicaoPadrao();

        String primeiroHash =
                VendaIdempotenciaUtils.calcularHash(
                        primeiraRequisicao
                );

        String segundoHash =
                VendaIdempotenciaUtils.calcularHash(
                        segundaRequisicao
                );

        assertEquals(
                primeiroHash,
                segundoHash
        );
    }

    @Test
    void devePreservarHashDaVersaoV1() {

        String hash =
                VendaIdempotenciaUtils.calcularHash(
                        criarRequisicaoPadrao()
                );

        assertEquals(
                HASH_REFERENCIA,
                hash
        );
    }

    // ==========================================
    // NORMALIZAÇÃO MONETÁRIA
    // ==========================================

    @Test
    void deveGerarMesmoHashParaDiferentesEscalasMonetarias() {

        VendaRequestDto primeiraRequisicao =
                criarRequisicao(
                        7L,
                        2,
                        FormaPagamento.PIX,
                        "10",
                        new BigDecimal("0")
                );

        VendaRequestDto segundaRequisicao =
                criarRequisicao(
                        7L,
                        2,
                        FormaPagamento.PIX,
                        "10.0",
                        new BigDecimal("0.0")
                );

        VendaRequestDto terceiraRequisicao =
                criarRequisicao(
                        7L,
                        2,
                        FormaPagamento.PIX,
                        "10.00",
                        new BigDecimal("0.00")
                );

        String primeiroHash =
                VendaIdempotenciaUtils.calcularHash(
                        primeiraRequisicao
                );

        String segundoHash =
                VendaIdempotenciaUtils.calcularHash(
                        segundaRequisicao
                );

        String terceiroHash =
                VendaIdempotenciaUtils.calcularHash(
                        terceiraRequisicao
                );

        assertEquals(primeiroHash, segundoHash);

        assertEquals(primeiroHash, terceiroHash);
    }

    @Test
    void deveGerarMesmoHashParaDescontoNuloEZero() {

        VendaRequestDto requisicaoComDescontoNulo =
                criarRequisicao(
                        7L,
                        2,
                        FormaPagamento.PIX,
                        "10.00",
                        null
                );

        VendaRequestDto requisicaoComDescontoZero =
                criarRequisicaoPadrao();

        assertEquals(
                VendaIdempotenciaUtils.calcularHash(
                        requisicaoComDescontoNulo
                ),
                VendaIdempotenciaUtils.calcularHash(
                        requisicaoComDescontoZero
                )
        );
    }

    @Test
    void deveNormalizarValoresComZerosDecimaisExcedentes() {

        VendaRequestDto requisicao =
                criarRequisicao(
                        7L,
                        2,
                        FormaPagamento.PIX,
                        "10.0000",
                        new BigDecimal("0.0000")
                );

        assertEquals(
                VendaIdempotenciaUtils.calcularHash(
                        criarRequisicaoPadrao()
                ),
                VendaIdempotenciaUtils.calcularHash(
                        requisicao
                )
        );
    }

    // ==========================================
    // NORMALIZAÇÃO DOS ITENS
    // ==========================================

    @Test
    void deveGerarMesmoHashParaProdutosRepetidos() {

        VendaRequestDto requisicaoAgrupada =
                criarRequisicaoPadrao();

        VendaRequestDto requisicaoSeparada =
                new VendaRequestDto(
                        List.of(
                                new ItemVendaRequestDto(7L, 1),
                                new ItemVendaRequestDto(7L, 1)
                        ),
                        List.of(
                                new PagamentoVendaRequestDto(
                                        FormaPagamento.PIX,
                                        new BigDecimal("10.00")
                                )
                        ),
                        BigDecimal.ZERO
                );

        assertEquals(
                VendaIdempotenciaUtils.calcularHash(
                        requisicaoAgrupada
                ),
                VendaIdempotenciaUtils.calcularHash(
                        requisicaoSeparada
                )
        );
    }

    @Test
    void deveGerarMesmoHashIndependentementeDaOrdemDosProdutos() {

        List<PagamentoVendaRequestDto> pagamentos =
                List.of(
                        new PagamentoVendaRequestDto(
                                FormaPagamento.PIX,
                                new BigDecimal("30.00")
                        )
                );

        VendaRequestDto primeiraRequisicao =
                new VendaRequestDto(
                        List.of(
                                new ItemVendaRequestDto(7L, 2),
                                new ItemVendaRequestDto(8L, 4)
                        ),
                        pagamentos,
                        BigDecimal.ZERO
                );

        VendaRequestDto segundaRequisicao =
                new VendaRequestDto(
                        List.of(
                                new ItemVendaRequestDto(8L, 4),
                                new ItemVendaRequestDto(7L, 2)
                        ),
                        pagamentos,
                        BigDecimal.ZERO
                );

        assertEquals(
                VendaIdempotenciaUtils.calcularHash(
                        primeiraRequisicao
                ),
                VendaIdempotenciaUtils.calcularHash(
                        segundaRequisicao
                )
        );
    }

    // ==========================================
    // NORMALIZAÇÃO DOS PAGAMENTOS
    // ==========================================

    @Test
    void deveGerarMesmoHashIndependentementeDaOrdemDosPagamentos() {

        List<ItemVendaRequestDto> itens =
                List.of(
                        new ItemVendaRequestDto(7L, 2)
                );

        PagamentoVendaRequestDto pagamentoPix =
                new PagamentoVendaRequestDto(
                        FormaPagamento.PIX,
                        new BigDecimal("6.00")
                );

        PagamentoVendaRequestDto pagamentoDinheiro =
                new PagamentoVendaRequestDto(
                        FormaPagamento.DINHEIRO,
                        new BigDecimal("4.00")
                );

        VendaRequestDto primeiraRequisicao =
                new VendaRequestDto(
                        itens,
                        List.of(
                                pagamentoPix,
                                pagamentoDinheiro
                        ),
                        BigDecimal.ZERO
                );

        VendaRequestDto segundaRequisicao =
                new VendaRequestDto(
                        itens,
                        List.of(
                                pagamentoDinheiro,
                                pagamentoPix
                        ),
                        BigDecimal.ZERO
                );

        assertEquals(
                VendaIdempotenciaUtils.calcularHash(
                        primeiraRequisicao
                ),
                VendaIdempotenciaUtils.calcularHash(
                        segundaRequisicao
                )
        );
    }

    @Test
    void deveOrdenarPagamentosDaMesmaFormaPeloValor() {

        List<ItemVendaRequestDto> itens =
                List.of(
                        new ItemVendaRequestDto(7L, 2)
                );

        PagamentoVendaRequestDto primeiroPagamento =
                new PagamentoVendaRequestDto(
                        FormaPagamento.PIX,
                        new BigDecimal("3.00")
                );

        PagamentoVendaRequestDto segundoPagamento =
                new PagamentoVendaRequestDto(
                        FormaPagamento.PIX,
                        new BigDecimal("7.00")
                );

        VendaRequestDto primeiraRequisicao =
                new VendaRequestDto(
                        itens,
                        List.of(
                                primeiroPagamento,
                                segundoPagamento
                        ),
                        BigDecimal.ZERO
                );

        VendaRequestDto segundaRequisicao =
                new VendaRequestDto(
                        itens,
                        List.of(
                                segundoPagamento,
                                primeiroPagamento
                        ),
                        BigDecimal.ZERO
                );

        assertEquals(
                VendaIdempotenciaUtils.calcularHash(
                        primeiraRequisicao
                ),
                VendaIdempotenciaUtils.calcularHash(
                        segundaRequisicao
                )
        );
    }

    @Test
    void devePreservarPagamentosSeparadosDaMesmaForma() {

        VendaRequestDto requisicaoComPagamentoUnico =
                criarRequisicaoPadrao();

        VendaRequestDto requisicaoComPagamentosSeparados =
                new VendaRequestDto(
                        List.of(
                                new ItemVendaRequestDto(7L, 2)
                        ),
                        List.of(
                                new PagamentoVendaRequestDto(
                                        FormaPagamento.PIX,
                                        new BigDecimal("5.00")
                                ),
                                new PagamentoVendaRequestDto(
                                        FormaPagamento.PIX,
                                        new BigDecimal("5.00")
                                )
                        ),
                        BigDecimal.ZERO
                );

        assertNotEquals(
                VendaIdempotenciaUtils.calcularHash(
                        requisicaoComPagamentoUnico
                ),
                VendaIdempotenciaUtils.calcularHash(
                        requisicaoComPagamentosSeparados
                )
        );
    }

    // ==========================================
    // DIFERENCIAÇÃO DE REQUISIÇÕES
    // ==========================================

    @Test
    void deveGerarHashDiferenteQuandoProdutoForAlterado() {

        VendaRequestDto requisicaoAlterada =
                criarRequisicao(
                        8L,
                        2,
                        FormaPagamento.PIX,
                        "10.00",
                        BigDecimal.ZERO
                );

        assertNotEquals(
                VendaIdempotenciaUtils.calcularHash(
                        criarRequisicaoPadrao()
                ),
                VendaIdempotenciaUtils.calcularHash(
                        requisicaoAlterada
                )
        );
    }

    @Test
    void deveGerarHashDiferenteQuandoQuantidadeForAlterada() {

        VendaRequestDto requisicaoAlterada =
                criarRequisicao(
                        7L,
                        3,
                        FormaPagamento.PIX,
                        "10.00",
                        BigDecimal.ZERO
                );

        assertNotEquals(
                VendaIdempotenciaUtils.calcularHash(
                        criarRequisicaoPadrao()
                ),
                VendaIdempotenciaUtils.calcularHash(
                        requisicaoAlterada
                )
        );
    }

    @Test
    void deveGerarHashDiferenteQuandoDescontoForAlterado() {

        VendaRequestDto requisicaoAlterada =
                criarRequisicao(
                        7L,
                        2,
                        FormaPagamento.PIX,
                        "10.00",
                        new BigDecimal("2.00")
                );

        assertNotEquals(
                VendaIdempotenciaUtils.calcularHash(
                        criarRequisicaoPadrao()
                ),
                VendaIdempotenciaUtils.calcularHash(
                        requisicaoAlterada
                )
        );
    }

    @Test
    void deveGerarHashDiferenteQuandoFormaPagamentoForAlterada() {

        VendaRequestDto requisicaoAlterada =
                criarRequisicao(
                        7L,
                        2,
                        FormaPagamento.DINHEIRO,
                        "10.00",
                        BigDecimal.ZERO
                );

        assertNotEquals(
                VendaIdempotenciaUtils.calcularHash(
                        criarRequisicaoPadrao()
                ),
                VendaIdempotenciaUtils.calcularHash(
                        requisicaoAlterada
                )
        );
    }

    @Test
    void deveGerarHashDiferenteQuandoValorPagamentoForAlterado() {

        VendaRequestDto requisicaoAlterada =
                criarRequisicao(
                        7L,
                        2,
                        FormaPagamento.PIX,
                        "12.00",
                        BigDecimal.ZERO
                );

        assertNotEquals(
                VendaIdempotenciaUtils.calcularHash(
                        criarRequisicaoPadrao()
                ),
                VendaIdempotenciaUtils.calcularHash(
                        requisicaoAlterada
                )
        );
    }

    // ==========================================
    // PROTEÇÃO CONTRA VALORES INVÁLIDOS
    // ==========================================

    @Test
    void deveRejeitarQuantidadeAgrupadaAcimaDoLimite() {

        VendaRequestDto requisicao =
                new VendaRequestDto(
                        List.of(
                                new ItemVendaRequestDto(
                                        7L,
                                        Integer.MAX_VALUE
                                ),
                                new ItemVendaRequestDto(
                                        7L,
                                        1
                                )
                        ),
                        List.of(
                                new PagamentoVendaRequestDto(
                                        FormaPagamento.PIX,
                                        new BigDecimal("10.00")
                                )
                        ),
                        BigDecimal.ZERO
                );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> VendaIdempotenciaUtils
                                .calcularHash(requisicao)
                );

        assertEquals(
                "Quantidade excede o limite permitido "
                        + "para o produto de id: 7",
                exception.getMessage()
        );
    }

    @Test
    void deveAceitarQuantidadeAgrupadaNoLimiteDoInteger() {

        VendaRequestDto requisicaoAgrupada =
                criarRequisicao(
                        7L,
                        Integer.MAX_VALUE,
                        FormaPagamento.PIX,
                        "10.00",
                        BigDecimal.ZERO
                );

        VendaRequestDto requisicaoSeparada =
                new VendaRequestDto(
                        List.of(
                                new ItemVendaRequestDto(
                                        7L,
                                        Integer.MAX_VALUE - 1
                                ),
                                new ItemVendaRequestDto(
                                        7L,
                                        1
                                )
                        ),
                        List.of(
                                new PagamentoVendaRequestDto(
                                        FormaPagamento.PIX,
                                        new BigDecimal("10.00")
                                )
                        ),
                        BigDecimal.ZERO
                );

        assertEquals(
                VendaIdempotenciaUtils.calcularHash(
                        requisicaoAgrupada
                ),
                VendaIdempotenciaUtils.calcularHash(
                        requisicaoSeparada
                )
        );
    }

    @Test
    void deveRejeitarPagamentoComPrecisaoInvalida() {

        VendaRequestDto requisicao =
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
                        () -> VendaIdempotenciaUtils
                                .calcularHash(requisicao)
                );

        assertEquals(
                "Valor monetário possui precisão inválida.",
                exception.getMessage()
        );
    }

    @Test
    void deveRejeitarDescontoComPrecisaoInvalida() {

        VendaRequestDto requisicao =
                criarRequisicao(
                        7L,
                        2,
                        FormaPagamento.PIX,
                        "10.00",
                        new BigDecimal("0.001")
                );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> VendaIdempotenciaUtils
                                .calcularHash(requisicao)
                );

        assertEquals(
                "Valor monetário possui precisão inválida.",
                exception.getMessage()
        );
    }
}