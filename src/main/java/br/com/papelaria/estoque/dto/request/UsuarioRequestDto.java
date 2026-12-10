
package br.com.papelaria.estoque.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UsuarioRequestDto(

        @NotBlank
        @Size(max = 100)
        String nome,

        @NotBlank
        @Size(max = 50)
        String username,

        @NotBlank
        @Size(min = 8)
        String senha

) {
}
