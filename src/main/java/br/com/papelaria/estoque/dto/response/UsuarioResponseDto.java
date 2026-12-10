package br.com.papelaria.estoque.dto.response;

import br.com.papelaria.estoque.entity.enums.PerfilUsuario;

public record UsuarioResponseDto(

        Long id,
        String nome,
        String username,
        PerfilUsuario perfil,
        Boolean ativo
) {
}
