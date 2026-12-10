package br.com.papelaria.estoque.service;

import br.com.papelaria.estoque.config.UsuarioDetails;
import br.com.papelaria.estoque.dto.request.UsuarioRequestDto;
import br.com.papelaria.estoque.dto.response.UsuarioResponseDto;
import br.com.papelaria.estoque.dto.update.UsuarioSenhaUpdateDto;
import br.com.papelaria.estoque.dto.update.UsuarioUpdateDto;
import br.com.papelaria.estoque.entity.Usuario;
import br.com.papelaria.estoque.entity.enums.PerfilUsuario;
import br.com.papelaria.estoque.exception.UsuarioNotFoundException;
import br.com.papelaria.estoque.repository.UsuarioRepository;
import br.com.papelaria.estoque.util.SenhaValidator;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UsuarioService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    private UsuarioResponseDto converterParaResponse(Usuario usuario) {
        return new UsuarioResponseDto(
                usuario.getId(),
                usuario.getNome(),
                usuario.getUsername(),
                usuario.getPerfil(),
                usuario.getAtivo()
        );
    }

    public UsuarioResponseDto cadastrarFuncionario(UsuarioRequestDto dto) {

        if (usuarioRepository.findByUsername(dto.username()).isPresent()) {
            throw new IllegalArgumentException(
                    "Nome de usuário já está em uso."
            );
        }

        SenhaValidator.validar(dto.senha());

        Usuario usuario = Usuario.builder()
                .nome(dto.nome())
                .username(dto.username())
                .senha(passwordEncoder.encode(dto.senha()))
                .perfil(PerfilUsuario.FUNCIONARIO)
                .ativo(true)
                .build();

        Usuario usuarioSalvo = usuarioRepository.save(usuario);

        return converterParaResponse(usuarioSalvo);
    }

    public UsuarioResponseDto buscarPorId(Long id) {

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new UsuarioNotFoundException(
                        "Usuário com o id: " + id + " não encontrado."
                ));

        return converterParaResponse(usuario);
    }

    public List<UsuarioResponseDto> listarUsuarios() {

        return usuarioRepository.findAll()
                .stream()
                .map(this::converterParaResponse)
                .toList();
    }

    @Transactional
    public UsuarioResponseDto atualizarFuncionario(
            Long id, UsuarioUpdateDto dto
    ) {

        Usuario usuario = usuarioRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new UsuarioNotFoundException(
                        "Usuário com o id: " + id + " não encontrado."
                ));

        if (usuario.getPerfil() == PerfilUsuario.ADMIN) {
            throw new IllegalArgumentException(
                    "Não é permitido editar um administrador."
            );
        }

        usuarioRepository.findByUsername(dto.username())
                .ifPresent(usuarioExistente -> {

                    if (!usuarioExistente.getId().equals(usuario.getId())) {
                        throw new IllegalArgumentException(
                                "Nome de usuário já está em uso."
                        );
                    }
                });

        usuario.setNome(dto.nome());
        usuario.setUsername(dto.username());

        Usuario usuarioAtualizado = usuarioRepository.save(usuario);

        return converterParaResponse(usuarioAtualizado);
    }

    @Transactional
    public void redefinirSenhaFuncionario(
            Long id, UsuarioSenhaUpdateDto dto
    ) {

        Usuario usuario = usuarioRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new UsuarioNotFoundException(
                        "Usuário com o id: " + id + " não encontrado."
                ));

        if (usuario.getPerfil() == PerfilUsuario.ADMIN) {
            throw new IllegalArgumentException(
                    "Não é permitido redefinir a senha de um administrador por este endpoint."
            );
        }

        SenhaValidator.validar(dto.novaSenha());

        usuario.setSenha(passwordEncoder.encode(dto.novaSenha()));
        usuario.setVersaoToken(usuario.getVersaoToken() + 1L);

        usuarioRepository.save(usuario);
    }

    @Transactional
    public void reativarFuncionario(Long id) {

        Usuario usuario = usuarioRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new UsuarioNotFoundException(
                        "Usuário com o id: " + id + " não encontrado."
                ));

        if (usuario.getPerfil() == PerfilUsuario.ADMIN) {
            throw new IllegalArgumentException(
                    "Não é permitido alterar a situação de um administrador."
            );
        }

        usuario.setAtivo(true);

        usuarioRepository.save(usuario);
    }

    @Transactional
    public void desativarFuncionario(Long id) {

        Usuario usuario = usuarioRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new UsuarioNotFoundException(
                        "Usuário com o id: " + id + " não encontrado."
                ));

        if (usuario.getPerfil() == PerfilUsuario.ADMIN) {
            throw new IllegalArgumentException(
                    "Não é permitido desativar um administrador."
            );
        }

        usuario.setAtivo(false);
        usuario.setVersaoToken(usuario.getVersaoToken() + 1L);

        usuarioRepository.save(usuario);
    }

    @Override
    public UserDetails loadUserByUsername(String username)
            throws UsernameNotFoundException {

        Usuario usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Usuário não encontrado."
                ));

        return new UsuarioDetails(usuario);
    }
}