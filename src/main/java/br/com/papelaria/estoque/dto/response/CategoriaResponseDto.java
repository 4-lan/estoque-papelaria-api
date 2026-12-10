package br.com.papelaria.estoque.dto.response;

public record CategoriaResponseDto(
        Long id,
        String nome,
        String descricao
) {
}
