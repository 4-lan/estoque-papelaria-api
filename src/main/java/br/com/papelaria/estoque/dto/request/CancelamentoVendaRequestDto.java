package br.com.papelaria.estoque.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CancelamentoVendaRequestDto(

        @NotBlank(message = "O motivo do cancelamento é obrigatório.")
        @Size(
                max = 255,
                message = "O motivo deve possuir no máximo 255 caracteres."
        )
        String motivo
) {
}
