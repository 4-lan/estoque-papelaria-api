package br.com.papelaria.estoque.util;

import java.nio.charset.StandardCharsets;

public final class SenhaValidator {

    private SenhaValidator() {
    }

    public static void validar(String senha) {

        if (senha == null || senha.isBlank()) {
            throw new IllegalArgumentException(
                    "A senha é obrigatória."
            );
        }

        if (senha.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException(
                    "A senha não pode ultrapassar 72 bytes."
            );
        }
    }
}
