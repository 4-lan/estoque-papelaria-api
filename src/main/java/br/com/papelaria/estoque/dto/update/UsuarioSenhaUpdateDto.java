package br.com.papelaria.estoque.dto.update;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UsuarioSenhaUpdateDto(

        @NotBlank
        @Size(min = 8, max = 64)
        String novaSenha
) {
}
