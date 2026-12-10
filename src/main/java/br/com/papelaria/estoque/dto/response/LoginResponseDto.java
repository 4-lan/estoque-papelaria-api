package br.com.papelaria.estoque.dto.response;

public record LoginResponseDto(
        String token,
        String tipo
) {
}
