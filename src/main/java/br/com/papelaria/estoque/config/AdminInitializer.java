package br.com.papelaria.estoque.config;

import br.com.papelaria.estoque.entity.Usuario;
import br.com.papelaria.estoque.entity.enums.PerfilUsuario;
import br.com.papelaria.estoque.repository.UsuarioRepository;
import br.com.papelaria.estoque.util.SenhaValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.username}")
    private String username;

    @Value("${app.admin.password}")
    private String senha;

    @Override
    public void run(String... args) {

        if (usuarioRepository.existsByPerfil(PerfilUsuario.ADMIN)) {
            return;
        }

        SenhaValidator.validar(senha);

        Usuario admin = Usuario.builder()
                .nome("Administrador")
                .username(username)
                .senha(passwordEncoder.encode(senha))
                .perfil(PerfilUsuario.ADMIN)
                .ativo(true)
                .build();

        usuarioRepository.save(admin);

        System.out.println("Administrador inicial criado com sucesso!");
    }
}