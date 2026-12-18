package br.com.papelaria.estoque.util;

import br.com.papelaria.estoque.dto.request.ItemVendaRequestDto;
import br.com.papelaria.estoque.dto.request.PagamentoVendaRequestDto;
import br.com.papelaria.estoque.dto.request.VendaRequestDto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

public final class VendaIdempotenciaUtils {

    private static final String VERSAO_HASH = "v1";

    private VendaIdempotenciaUtils() {
    }

    public static UUID validarChave(String chave) {

        if (chave == null || chave.isBlank()) {
            throw new IllegalArgumentException(
                    "A chave de idempotência é obrigatória."
            );
        }

        try {
            UUID uuid = UUID.fromString(chave);

            if (!uuid.toString().equalsIgnoreCase(chave)) {
                throw new IllegalArgumentException(
                        "Formato de UUID inválido."
                );
            }

            return uuid;

        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "A chave de idempotência deve ser um UUID válido."
            );
        }
    }

    public static String calcularHash(VendaRequestDto dto) {

        String requisicaoNormalizada = normalizarRequisicao(dto);

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    requisicaoNormalizada.getBytes(
                            StandardCharsets.UTF_8
                    )
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "Não foi possível calcular o hash da venda.",
                    e
            );
        }
    }

    private static String normalizarRequisicao(
            VendaRequestDto dto
    ) {

        StringBuilder resultado = new StringBuilder();

        resultado.append(VERSAO_HASH);

        resultado.append("|desconto=")
                .append(normalizarValor(
                        dto.desconto() != null
                                ? dto.desconto()
                                : BigDecimal.ZERO
                ));

        resultado.append("|itens=");

        Map<Long, Integer> itensAgrupados =
                agruparItens(dto);

        itensAgrupados.forEach((produtoId, quantidade) ->
                resultado.append(produtoId)
                        .append(':')
                        .append(quantidade)
                        .append(';')
        );

        resultado.append("|pagamentos=");

        dto.pagamentos()
                .stream()
                .sorted(
                        Comparator.comparing(
                                (PagamentoVendaRequestDto pagamento) ->
                                        pagamento.formaPagamento().name()
                        ).thenComparing(
                                PagamentoVendaRequestDto::valor
                        )
                )
                .forEach(pagamento ->
                        resultado.append(
                                        pagamento.formaPagamento().name()
                                )
                                .append(':')
                                .append(normalizarValor(
                                        pagamento.valor()
                                ))
                                .append(';')
                );

        return resultado.toString();
    }

    private static Map<Long, Integer> agruparItens(
            VendaRequestDto dto
    ) {

        Map<Long, Integer> itensAgrupados =
                new TreeMap<>();

        for (ItemVendaRequestDto item : dto.itens()) {

            try {
                itensAgrupados.merge(
                        item.produtoId(),
                        item.quantidade(),
                        Math::addExact
                );

            } catch (ArithmeticException e) {
                throw new IllegalArgumentException(
                        "Quantidade excede o limite permitido "
                                + "para o produto de id: "
                                + item.produtoId()
                );
            }
        }

        return itensAgrupados;
    }

    private static String normalizarValor(
            BigDecimal valor
    ) {

        try {
            return valor
                    .setScale(2, RoundingMode.UNNECESSARY)
                    .toPlainString();

        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(
                    "Valor monetário possui precisão inválida."
            );
        }
    }
}