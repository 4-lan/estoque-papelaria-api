package br.com.papelaria.estoque.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoriaRequestDto(

        @NotBlank
        @Size(max = 100)
        String nome,

        @Size(max = 255)
        String descricao
) {
}
