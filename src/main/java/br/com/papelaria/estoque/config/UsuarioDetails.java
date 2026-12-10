package br.com.papelaria.estoque.config;

import br.com.papelaria.estoque.entity.Usuario;
import br.com.papelaria.estoque.entity.enums.PerfilUsuario;
import lombok.Getter;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

@Getter
public class UsuarioDetails implements UserDetails, CredentialsContainer {

    private final Long id;
    private final String nome;
    private final String username;
    private String password;
    private final PerfilUsuario perfil;
    private final Boolean ativo;
    private final Long versaoToken;

    public UsuarioDetails(Usuario usuario) {
        this.id = usuario.getId();
        this.nome = usuario.getNome();
        this.username = usuario.getUsername();
        this.password = usuario.getSenha();
        this.perfil = usuario.getPerfil();
        this.ativo = usuario.getAtivo();
        this.versaoToken = usuario.getVersaoToken();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(
                new SimpleGrantedAuthority("ROLE_" + perfil.name())
        );
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return Boolean.TRUE.equals(ativo);
    }

    @Override
    public void eraseCredentials() {
        this.password = null;
    }
}