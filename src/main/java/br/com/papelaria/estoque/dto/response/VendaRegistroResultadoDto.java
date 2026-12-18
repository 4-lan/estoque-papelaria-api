package br.com.papelaria.estoque.dto.response;

import java.util.Objects;

public record VendaRegistroResultadoDto(

        VendaResponseDto venda,

        boolean novaVenda

) {

    public VendaRegistroResultadoDto {
        Objects.requireNonNull(
                venda,
                "O resultado deve possuir uma venda."
        );
    }

    public static VendaRegistroResultadoDto criada(
            VendaResponseDto venda
    ) {
        return new VendaRegistroResultadoDto(
                venda,
                true
        );
    }

    public static VendaRegistroResultadoDto recuperada(
            VendaResponseDto venda
    ) {
        return new VendaRegistroResultadoDto(
                venda,
                false
        );
    }
}