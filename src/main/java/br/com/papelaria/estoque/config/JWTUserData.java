package br.com.papelaria.estoque.config;

import lombok.Builder;

@Builder
public record JWTUserData(
        Long id,
        Long versaoToken
) {
}
