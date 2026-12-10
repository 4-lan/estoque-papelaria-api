package br.com.papelaria.estoque.dto.update;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UsuarioUpdateDto(

        @NotBlank
        @Size(max = 100)
        String nome,

        @NotBlank
        @Size(max = 50)
        String username

) {
}