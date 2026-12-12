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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioService usuarioService;

    private Usuario criarUsuario(
            Long id,
            String nome,
            String username,
            String senha,
            PerfilUsuario perfil,
            boolean ativo,
            Long versaoToken
    ) {

        Usuario usuario = new Usuario();

        usuario.setId(id);
        usuario.setNome(nome);
        usuario.setUsername(username);
        usuario.setSenha(senha);
        usuario.setPerfil(perfil);
        usuario.setAtivo(ativo);
        usuario.setVersaoToken(versaoToken);

        return usuario;
    }

    @Test
    void deveCadastrarFuncionarioComSucesso() {

        // Arrange
        UsuarioRequestDto dto = new UsuarioRequestDto(
                "Funcionário Teste",
                "funcionario.teste",
                "SenhaTeste123!"
        );

        when(usuarioRepository.findByUsername("funcionario.teste"))
                .thenReturn(Optional.empty());

        when(passwordEncoder.encode("SenhaTeste123!"))
                .thenReturn("senha-codificada-teste");

        when(usuarioRepository.save(any(Usuario.class)))
                .thenAnswer(invocation -> {

                    Usuario usuario = invocation.getArgument(0);

                    usuario.setId(1L);

                    return usuario;
                });

        // Act
        UsuarioResponseDto resultado =
                usuarioService.cadastrarFuncionario(dto);

        // Assert
        assertNotNull(resultado);

        assertEquals(1L, resultado.id());
        assertEquals("Funcionário Teste", resultado.nome());
        assertEquals("funcionario.teste", resultado.username());
        assertEquals(PerfilUsuario.FUNCIONARIO, resultado.perfil());
        assertTrue(resultado.ativo());

        ArgumentCaptor<Usuario> captor =
                ArgumentCaptor.forClass(Usuario.class);

        verify(usuarioRepository)
                .findByUsername("funcionario.teste");

        verify(passwordEncoder)
                .encode("SenhaTeste123!");

        verify(usuarioRepository)
                .save(captor.capture());

        Usuario usuarioSalvo = captor.getValue();

        assertEquals("Funcionário Teste", usuarioSalvo.getNome());
        assertEquals("funcionario.teste", usuarioSalvo.getUsername());

        assertEquals(
                "senha-codificada-teste",
                usuarioSalvo.getSenha()
        );

        assertNotEquals(dto.senha(), usuarioSalvo.getSenha());

        assertEquals(
                PerfilUsuario.FUNCIONARIO,
                usuarioSalvo.getPerfil()
        );

        assertTrue(usuarioSalvo.getAtivo());
        assertEquals(0L, usuarioSalvo.getVersaoToken());

        verifyNoMoreInteractions(
                usuarioRepository,
                passwordEncoder
        );
    }

    @Test
    void deveImpedirCadastroComUsernameDuplicado() {

        // Arrange
        Usuario usuarioExistente = criarUsuario(
                1L,
                "Funcionário Existente",
                "funcionario.teste",
                "senha-codificada",
                PerfilUsuario.FUNCIONARIO,
                true,
                0L
        );

        UsuarioRequestDto dto = new UsuarioRequestDto(
                "Novo Funcionário",
                "funcionario.teste",
                "SenhaTeste123!"
        );

        when(usuarioRepository.findByUsername("funcionario.teste"))
                .thenReturn(Optional.of(usuarioExistente));

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.cadastrarFuncionario(dto)
        );

        assertEquals(
                "Nome de usuário já está em uso.",
                exception.getMessage()
        );

        verify(usuarioRepository)
                .findByUsername("funcionario.teste");

        verify(usuarioRepository, never())
                .save(any(Usuario.class));

        verifyNoInteractions(passwordEncoder);

        verifyNoMoreInteractions(usuarioRepository);
    }

    @Test
    void deveImpedirCadastroComSenhaSuperiorA72Bytes() {

        // Arrange
        String senhaInvalida = "á".repeat(37);

        UsuarioRequestDto dto = new UsuarioRequestDto(
                "Funcionário Teste",
                "funcionario.teste",
                senhaInvalida
        );

        when(usuarioRepository.findByUsername("funcionario.teste"))
                .thenReturn(Optional.empty());

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.cadastrarFuncionario(dto)
        );

        assertEquals(
                "A senha não pode ultrapassar 72 bytes.",
                exception.getMessage()
        );

        verify(usuarioRepository)
                .findByUsername("funcionario.teste");

        verify(usuarioRepository, never())
                .save(any(Usuario.class));

        verifyNoInteractions(passwordEncoder);

        verifyNoMoreInteractions(usuarioRepository);
    }

    @Test
    void deveBuscarUsuarioPorIdComSucesso() {

        // Arrange
        Usuario usuario = criarUsuario(
                1L,
                "Funcionário Teste",
                "funcionario.teste",
                "senha-codificada",
                PerfilUsuario.FUNCIONARIO,
                true,
                3L
        );

        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(usuario));

        // Act
        UsuarioResponseDto resultado =
                usuarioService.buscarPorId(1L);

        // Assert
        assertNotNull(resultado);

        assertEquals(1L, resultado.id());
        assertEquals("Funcionário Teste", resultado.nome());
        assertEquals("funcionario.teste", resultado.username());
        assertEquals(PerfilUsuario.FUNCIONARIO, resultado.perfil());
        assertTrue(resultado.ativo());

        verify(usuarioRepository)
                .findById(1L);

        verifyNoInteractions(passwordEncoder);

        verifyNoMoreInteractions(usuarioRepository);
    }

    @Test
    void deveLancarExcecaoAoBuscarUsuarioInexistente() {

        // Arrange
        when(usuarioRepository.findById(999L))
                .thenReturn(Optional.empty());

        // Act e Assert
        UsuarioNotFoundException exception = assertThrows(
                UsuarioNotFoundException.class,
                () -> usuarioService.buscarPorId(999L)
        );

        assertEquals(
                "Usuário com o id: 999 não encontrado.",
                exception.getMessage()
        );

        verify(usuarioRepository)
                .findById(999L);

        verifyNoInteractions(passwordEncoder);

        verifyNoMoreInteractions(usuarioRepository);
    }

    @Test
    void deveListarTodosOsUsuariosComSucesso() {

        // Arrange
        Usuario administrador = criarUsuario(
                1L,
                "Administrador",
                "admin",
                "senha-codificada-admin",
                PerfilUsuario.ADMIN,
                true,
                0L
        );

        Usuario funcionario = criarUsuario(
                2L,
                "Funcionário Teste",
                "funcionario.teste",
                "senha-codificada-funcionario",
                PerfilUsuario.FUNCIONARIO,
                false,
                3L
        );

        when(usuarioRepository.findAll())
                .thenReturn(List.of(administrador, funcionario));

        // Act
        List<UsuarioResponseDto> resultado =
                usuarioService.listarUsuarios();

        // Assert
        assertNotNull(resultado);

        assertEquals(2, resultado.size());

        UsuarioResponseDto primeiro = resultado.get(0);

        assertEquals(1L, primeiro.id());
        assertEquals("Administrador", primeiro.nome());
        assertEquals("admin", primeiro.username());
        assertEquals(PerfilUsuario.ADMIN, primeiro.perfil());
        assertTrue(primeiro.ativo());

        UsuarioResponseDto segundo = resultado.get(1);

        assertEquals(2L, segundo.id());
        assertEquals("Funcionário Teste", segundo.nome());
        assertEquals("funcionario.teste", segundo.username());
        assertEquals(PerfilUsuario.FUNCIONARIO, segundo.perfil());
        assertFalse(segundo.ativo());

        verify(usuarioRepository).findAll();

        verifyNoInteractions(passwordEncoder);

        verifyNoMoreInteractions(usuarioRepository);
    }

    @Test
    void deveRetornarListaVaziaQuandoNaoExistiremUsuarios() {

        // Arrange
        when(usuarioRepository.findAll())
                .thenReturn(List.of());

        // Act
        List<UsuarioResponseDto> resultado =
                usuarioService.listarUsuarios();

        // Assert
        assertNotNull(resultado);

        assertTrue(resultado.isEmpty());

        verify(usuarioRepository).findAll();

        verifyNoInteractions(passwordEncoder);

        verifyNoMoreInteractions(usuarioRepository);
    }

    @Test
    void deveAtualizarFuncionarioPreservandoDadosDeSeguranca() {

        // Arrange
        Usuario funcionario = criarUsuario(
                1L,
                "Funcionário Teste",
                "funcionario.teste",
                "senha-codificada",
                PerfilUsuario.FUNCIONARIO,
                false,
                3L
        );

        UsuarioUpdateDto dto = new UsuarioUpdateDto(
                "Funcionário Atualizado",
                "funcionario.novo"
        );

        when(usuarioRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(funcionario));

        when(usuarioRepository.findByUsername("funcionario.novo"))
                .thenReturn(Optional.empty());

        when(usuarioRepository.save(any(Usuario.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0)
                );

        // Act
        UsuarioResponseDto resultado =
                usuarioService.atualizarFuncionario(1L, dto);

        // Assert
        assertNotNull(resultado);

        assertEquals(1L, resultado.id());
        assertEquals("Funcionário Atualizado", resultado.nome());
        assertEquals("funcionario.novo", resultado.username());
        assertEquals(PerfilUsuario.FUNCIONARIO, resultado.perfil());
        assertFalse(resultado.ativo());

        ArgumentCaptor<Usuario> captor =
                ArgumentCaptor.forClass(Usuario.class);

        verify(usuarioRepository)
                .findByIdForUpdate(1L);

        verify(usuarioRepository)
                .findByUsername("funcionario.novo");

        verify(usuarioRepository)
                .save(captor.capture());

        Usuario usuarioSalvo = captor.getValue();

        assertSame(funcionario, usuarioSalvo);

        assertEquals(1L, usuarioSalvo.getId());

        assertEquals(
                "Funcionário Atualizado",
                usuarioSalvo.getNome()
        );

        assertEquals(
                "funcionario.novo",
                usuarioSalvo.getUsername()
        );

        assertEquals(
                "senha-codificada",
                usuarioSalvo.getSenha()
        );

        assertEquals(
                PerfilUsuario.FUNCIONARIO,
                usuarioSalvo.getPerfil()
        );

        assertFalse(usuarioSalvo.getAtivo());

        assertEquals(3L, usuarioSalvo.getVersaoToken());

        verifyNoInteractions(passwordEncoder);

        verifyNoMoreInteractions(usuarioRepository);
    }

    @Test
    void deveImpedirAtualizacaoDeUsuarioInexistente() {

        // Arrange
        UsuarioUpdateDto dto = new UsuarioUpdateDto(
                "Funcionário Atualizado",
                "funcionario.novo"
        );

        when(usuarioRepository.findByIdForUpdate(999L))
                .thenReturn(Optional.empty());

        // Act e Assert
        UsuarioNotFoundException exception = assertThrows(
                UsuarioNotFoundException.class,
                () -> usuarioService.atualizarFuncionario(999L, dto)
        );

        assertEquals(
                "Usuário com o id: 999 não encontrado.",
                exception.getMessage()
        );

        verify(usuarioRepository)
                .findByIdForUpdate(999L);

        verify(usuarioRepository, never())
                .findByUsername(anyString());

        verify(usuarioRepository, never())
                .save(any(Usuario.class));

        verifyNoInteractions(passwordEncoder);

        verifyNoMoreInteractions(usuarioRepository);
    }

    @Test
    void deveImpedirAtualizacaoDeAdministrador() {

        // Arrange
        Usuario administrador = criarUsuario(
                1L,
                "Administrador",
                "admin",
                "senha-codificada-admin",
                PerfilUsuario.ADMIN,
                true,
                2L
        );

        UsuarioUpdateDto dto = new UsuarioUpdateDto(
                "Administrador Alterado",
                "admin.novo"
        );

        when(usuarioRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(administrador));

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.atualizarFuncionario(1L, dto)
        );

        assertEquals(
                "Não é permitido editar um administrador.",
                exception.getMessage()
        );

        assertEquals("Administrador", administrador.getNome());
        assertEquals("admin", administrador.getUsername());

        assertEquals(
                "senha-codificada-admin",
                administrador.getSenha()
        );

        assertEquals(
                PerfilUsuario.ADMIN,
                administrador.getPerfil()
        );

        assertTrue(administrador.getAtivo());
        assertEquals(2L, administrador.getVersaoToken());

        verify(usuarioRepository)
                .findByIdForUpdate(1L);

        verify(usuarioRepository, never())
                .findByUsername(anyString());

        verify(usuarioRepository, never())
                .save(any(Usuario.class));

        verifyNoInteractions(passwordEncoder);

        verifyNoMoreInteractions(usuarioRepository);
    }

    @Test
    void deveImpedirAtualizacaoComUsernameDuplicado() {

        // Arrange
        Usuario funcionario = criarUsuario(
                1L,
                "Funcionário Um",
                "funcionario.um",
                "senha-codificada-um",
                PerfilUsuario.FUNCIONARIO,
                true,
                3L
        );

        Usuario outroFuncionario = criarUsuario(
                2L,
                "Funcionário Dois",
                "funcionario.dois",
                "senha-codificada-dois",
                PerfilUsuario.FUNCIONARIO,
                true,
                0L
        );

        UsuarioUpdateDto dto = new UsuarioUpdateDto(
                "Funcionário Atualizado",
                "funcionario.dois"
        );

        when(usuarioRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(funcionario));

        when(usuarioRepository.findByUsername("funcionario.dois"))
                .thenReturn(Optional.of(outroFuncionario));

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.atualizarFuncionario(1L, dto)
        );

        assertEquals(
                "Nome de usuário já está em uso.",
                exception.getMessage()
        );

        assertEquals("Funcionário Um", funcionario.getNome());
        assertEquals("funcionario.um", funcionario.getUsername());

        assertEquals(
                "senha-codificada-um",
                funcionario.getSenha()
        );

        assertEquals(
                PerfilUsuario.FUNCIONARIO,
                funcionario.getPerfil()
        );

        assertTrue(funcionario.getAtivo());
        assertEquals(3L, funcionario.getVersaoToken());

        verify(usuarioRepository)
                .findByIdForUpdate(1L);

        verify(usuarioRepository)
                .findByUsername("funcionario.dois");

        verify(usuarioRepository, never())
                .save(any(Usuario.class));

        verifyNoInteractions(passwordEncoder);

        verifyNoMoreInteractions(usuarioRepository);
    }

    @Test
    void devePermitirAtualizacaoMantendoProprioUsername() {

        // Arrange
        Usuario funcionario = criarUsuario(
                1L,
                "Funcionário Teste",
                "funcionario.teste",
                "senha-codificada",
                PerfilUsuario.FUNCIONARIO,
                true,
                4L
        );

        UsuarioUpdateDto dto = new UsuarioUpdateDto(
                "Funcionário Atualizado",
                "funcionario.teste"
        );

        when(usuarioRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(funcionario));

        when(usuarioRepository.findByUsername("funcionario.teste"))
                .thenReturn(Optional.of(funcionario));

        when(usuarioRepository.save(any(Usuario.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0)
                );

        // Act
        UsuarioResponseDto resultado =
                usuarioService.atualizarFuncionario(1L, dto);

        // Assert
        assertNotNull(resultado);

        assertEquals(1L, resultado.id());
        assertEquals("Funcionário Atualizado", resultado.nome());
        assertEquals("funcionario.teste", resultado.username());
        assertEquals(PerfilUsuario.FUNCIONARIO, resultado.perfil());
        assertTrue(resultado.ativo());

        ArgumentCaptor<Usuario> captor =
                ArgumentCaptor.forClass(Usuario.class);

        verify(usuarioRepository)
                .findByIdForUpdate(1L);

        verify(usuarioRepository)
                .findByUsername("funcionario.teste");

        verify(usuarioRepository)
                .save(captor.capture());

        Usuario usuarioSalvo = captor.getValue();

        assertSame(funcionario, usuarioSalvo);

        assertEquals(1L, usuarioSalvo.getId());

        assertEquals(
                "Funcionário Atualizado",
                usuarioSalvo.getNome()
        );

        assertEquals(
                "funcionario.teste",
                usuarioSalvo.getUsername()
        );

        assertEquals(
                "senha-codificada",
                usuarioSalvo.getSenha()
        );

        assertEquals(
                PerfilUsuario.FUNCIONARIO,
                usuarioSalvo.getPerfil()
        );

        assertTrue(usuarioSalvo.getAtivo());
        assertEquals(4L, usuarioSalvo.getVersaoToken());

        verifyNoInteractions(passwordEncoder);

        verifyNoMoreInteractions(usuarioRepository);
    }

    @Test
    void deveRedefinirSenhaEIncrementarVersaoToken() {

        // Arrange
        Usuario funcionario = criarUsuario(
                1L,
                "Funcionário Teste",
                "funcionario.teste",
                "senha-antiga-codificada",
                PerfilUsuario.FUNCIONARIO,
                true,
                3L
        );

        UsuarioSenhaUpdateDto dto = new UsuarioSenhaUpdateDto(
                "NovaSenha123!"
        );

        when(usuarioRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(funcionario));

        when(passwordEncoder.encode("NovaSenha123!"))
                .thenReturn("nova-senha-codificada");

        // Act
        usuarioService.redefinirSenhaFuncionario(1L, dto);

        // Assert
        ArgumentCaptor<Usuario> captor =
                ArgumentCaptor.forClass(Usuario.class);

        verify(usuarioRepository)
                .findByIdForUpdate(1L);

        verify(passwordEncoder)
                .encode("NovaSenha123!");

        verify(usuarioRepository)
                .save(captor.capture());

        Usuario usuarioSalvo = captor.getValue();

        assertSame(funcionario, usuarioSalvo);

        assertEquals(1L, usuarioSalvo.getId());
        assertEquals("Funcionário Teste", usuarioSalvo.getNome());
        assertEquals("funcionario.teste", usuarioSalvo.getUsername());

        assertEquals(
                "nova-senha-codificada",
                usuarioSalvo.getSenha()
        );

        assertNotEquals(
                dto.novaSenha(),
                usuarioSalvo.getSenha()
        );

        assertEquals(
                PerfilUsuario.FUNCIONARIO,
                usuarioSalvo.getPerfil()
        );

        assertTrue(usuarioSalvo.getAtivo());

        assertEquals(4L, usuarioSalvo.getVersaoToken());

        verifyNoMoreInteractions(
                usuarioRepository,
                passwordEncoder
        );
    }

    @Test
    void deveImpedirRedefinicaoDeSenhaDeUsuarioInexistente() {

        // Arrange
        UsuarioSenhaUpdateDto dto = new UsuarioSenhaUpdateDto(
                "NovaSenha123!"
        );

        when(usuarioRepository.findByIdForUpdate(999L))
                .thenReturn(Optional.empty());

        // Act e Assert
        UsuarioNotFoundException exception = assertThrows(
                UsuarioNotFoundException.class,
                () -> usuarioService.redefinirSenhaFuncionario(
                        999L,
                        dto
                )
        );

        assertEquals(
                "Usuário com o id: 999 não encontrado.",
                exception.getMessage()
        );

        verify(usuarioRepository)
                .findByIdForUpdate(999L);

        verify(usuarioRepository, never())
                .save(any(Usuario.class));

        verifyNoInteractions(passwordEncoder);

        verifyNoMoreInteractions(usuarioRepository);
    }

    @Test
    void deveImpedirRedefinicaoDeSenhaDeAdministrador() {

        // Arrange
        Usuario administrador = criarUsuario(
                1L,
                "Administrador",
                "admin",
                "senha-admin-codificada",
                PerfilUsuario.ADMIN,
                true,
                5L
        );

        UsuarioSenhaUpdateDto dto = new UsuarioSenhaUpdateDto(
                "NovaSenha123!"
        );

        when(usuarioRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(administrador));

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.redefinirSenhaFuncionario(
                        1L,
                        dto
                )
        );

        assertEquals(
                "Não é permitido redefinir a senha de um administrador por este endpoint.",
                exception.getMessage()
        );

        assertEquals(1L, administrador.getId());
        assertEquals("Administrador", administrador.getNome());
        assertEquals("admin", administrador.getUsername());

        assertEquals(
                "senha-admin-codificada",
                administrador.getSenha()
        );

        assertEquals(
                PerfilUsuario.ADMIN,
                administrador.getPerfil()
        );

        assertTrue(administrador.getAtivo());
        assertEquals(5L, administrador.getVersaoToken());

        verify(usuarioRepository)
                .findByIdForUpdate(1L);

        verify(usuarioRepository, never())
                .save(any(Usuario.class));

        verifyNoInteractions(passwordEncoder);

        verifyNoMoreInteractions(usuarioRepository);
    }

    @Test
    void deveImpedirRedefinicaoComSenhaInvalida() {

        // Arrange
        Usuario funcionario = criarUsuario(
                1L,
                "Funcionário Teste",
                "funcionario.teste",
                "senha-antiga-codificada",
                PerfilUsuario.FUNCIONARIO,
                true,
                3L
        );

        String senhaInvalida = "á".repeat(37);

        UsuarioSenhaUpdateDto dto = new UsuarioSenhaUpdateDto(
                senhaInvalida
        );

        when(usuarioRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(funcionario));

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.redefinirSenhaFuncionario(
                        1L,
                        dto
                )
        );

        assertEquals(
                "A senha não pode ultrapassar 72 bytes.",
                exception.getMessage()
        );

        assertEquals("Funcionário Teste", funcionario.getNome());
        assertEquals("funcionario.teste", funcionario.getUsername());

        assertEquals(
                "senha-antiga-codificada",
                funcionario.getSenha()
        );

        assertEquals(
                PerfilUsuario.FUNCIONARIO,
                funcionario.getPerfil()
        );

        assertTrue(funcionario.getAtivo());

        assertEquals(3L, funcionario.getVersaoToken());

        verify(usuarioRepository)
                .findByIdForUpdate(1L);

        verify(usuarioRepository, never())
                .save(any(Usuario.class));

        verifyNoInteractions(passwordEncoder);

        verifyNoMoreInteractions(usuarioRepository);
    }

    @Test
    void deveReativarFuncionarioComSucesso() {

        // Arrange
        Usuario funcionario = criarUsuario(
                1L,
                "Funcionário Teste",
                "funcionario.teste",
                "senha-codificada",
                PerfilUsuario.FUNCIONARIO,
                false,
                4L
        );

        when(usuarioRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(funcionario));

        // Act
        usuarioService.reativarFuncionario(1L);

        // Assert
        ArgumentCaptor<Usuario> captor =
                ArgumentCaptor.forClass(Usuario.class);

        verify(usuarioRepository)
                .findByIdForUpdate(1L);

        verify(usuarioRepository)
                .save(captor.capture());

        Usuario usuarioSalvo = captor.getValue();

        assertSame(funcionario, usuarioSalvo);

        assertEquals(1L, usuarioSalvo.getId());
        assertEquals("Funcionário Teste", usuarioSalvo.getNome());
        assertEquals("funcionario.teste", usuarioSalvo.getUsername());
        assertEquals("senha-codificada", usuarioSalvo.getSenha());

        assertEquals(
                PerfilUsuario.FUNCIONARIO,
                usuarioSalvo.getPerfil()
        );

        assertTrue(usuarioSalvo.getAtivo());

        assertEquals(4L, usuarioSalvo.getVersaoToken());

        verifyNoInteractions(passwordEncoder);

        verifyNoMoreInteractions(usuarioRepository);
    }

    @Test
    void deveImpedirReativacaoDeUsuarioInexistente() {

        // Arrange
        when(usuarioRepository.findByIdForUpdate(999L))
                .thenReturn(Optional.empty());

        // Act e Assert
        UsuarioNotFoundException exception = assertThrows(
                UsuarioNotFoundException.class,
                () -> usuarioService.reativarFuncionario(999L)
        );

        assertEquals(
                "Usuário com o id: 999 não encontrado.",
                exception.getMessage()
        );

        verify(usuarioRepository)
                .findByIdForUpdate(999L);

        verify(usuarioRepository, never())
                .save(any(Usuario.class));

        verifyNoInteractions(passwordEncoder);

        verifyNoMoreInteractions(usuarioRepository);
    }

    @Test
    void deveImpedirReativacaoDeAdministrador() {

        // Arrange
        Usuario administrador = criarUsuario(
                1L,
                "Administrador",
                "admin",
                "senha-admin-codificada",
                PerfilUsuario.ADMIN,
                false,
                5L
        );

        when(usuarioRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(administrador));

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.reativarFuncionario(1L)
        );

        assertEquals(
                "Não é permitido alterar a situação de um administrador.",
                exception.getMessage()
        );

        assertEquals(1L, administrador.getId());
        assertEquals("Administrador", administrador.getNome());
        assertEquals("admin", administrador.getUsername());

        assertEquals(
                "senha-admin-codificada",
                administrador.getSenha()
        );

        assertEquals(
                PerfilUsuario.ADMIN,
                administrador.getPerfil()
        );

        assertFalse(administrador.getAtivo());

        assertEquals(5L, administrador.getVersaoToken());

        verify(usuarioRepository)
                .findByIdForUpdate(1L);

        verify(usuarioRepository, never())
                .save(any(Usuario.class));

        verifyNoInteractions(passwordEncoder);

        verifyNoMoreInteractions(usuarioRepository);
    }

    @Test
    void deveDesativarFuncionarioEIncrementarVersaoToken() {

        // Arrange
        Usuario funcionario = criarUsuario(
                1L,
                "Funcionário Teste",
                "funcionario.teste",
                "senha-codificada",
                PerfilUsuario.FUNCIONARIO,
                true,
                4L
        );

        when(usuarioRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(funcionario));

        // Act
        usuarioService.desativarFuncionario(1L);

        // Assert
        ArgumentCaptor<Usuario> captor =
                ArgumentCaptor.forClass(Usuario.class);

        verify(usuarioRepository)
                .findByIdForUpdate(1L);

        verify(usuarioRepository)
                .save(captor.capture());

        Usuario usuarioSalvo = captor.getValue();

        assertSame(funcionario, usuarioSalvo);

        assertEquals(1L, usuarioSalvo.getId());
        assertEquals("Funcionário Teste", usuarioSalvo.getNome());
        assertEquals("funcionario.teste", usuarioSalvo.getUsername());

        assertEquals(
                "senha-codificada",
                usuarioSalvo.getSenha()
        );

        assertEquals(
                PerfilUsuario.FUNCIONARIO,
                usuarioSalvo.getPerfil()
        );

        assertFalse(usuarioSalvo.getAtivo());

        assertEquals(5L, usuarioSalvo.getVersaoToken());

        verify(usuarioRepository, never())
                .delete(any(Usuario.class));

        verify(usuarioRepository, never())
                .deleteById(anyLong());

        verifyNoInteractions(passwordEncoder);

        verifyNoMoreInteractions(usuarioRepository);
    }

    @Test
    void deveImpedirDesativacaoDeUsuarioInexistente() {

        // Arrange
        when(usuarioRepository.findByIdForUpdate(999L))
                .thenReturn(Optional.empty());

        // Act e Assert
        UsuarioNotFoundException exception = assertThrows(
                UsuarioNotFoundException.class,
                () -> usuarioService.desativarFuncionario(999L)
        );

        assertEquals(
                "Usuário com o id: 999 não encontrado.",
                exception.getMessage()
        );

        verify(usuarioRepository)
                .findByIdForUpdate(999L);

        verify(usuarioRepository, never())
                .save(any(Usuario.class));

        verify(usuarioRepository, never())
                .delete(any(Usuario.class));

        verify(usuarioRepository, never())
                .deleteById(anyLong());

        verifyNoInteractions(passwordEncoder);

        verifyNoMoreInteractions(usuarioRepository);
    }

    @Test
    void deveImpedirDesativacaoDeAdministrador() {

        // Arrange
        Usuario administrador = criarUsuario(
                1L,
                "Administrador",
                "admin",
                "senha-admin-codificada",
                PerfilUsuario.ADMIN,
                true,
                5L
        );

        when(usuarioRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(administrador));

        // Act e Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.desativarFuncionario(1L)
        );

        assertEquals(
                "Não é permitido desativar um administrador.",
                exception.getMessage()
        );

        assertEquals(1L, administrador.getId());
        assertEquals("Administrador", administrador.getNome());
        assertEquals("admin", administrador.getUsername());

        assertEquals(
                "senha-admin-codificada",
                administrador.getSenha()
        );

        assertEquals(
                PerfilUsuario.ADMIN,
                administrador.getPerfil()
        );

        assertTrue(administrador.getAtivo());

        assertEquals(5L, administrador.getVersaoToken());

        verify(usuarioRepository)
                .findByIdForUpdate(1L);

        verify(usuarioRepository, never())
                .save(any(Usuario.class));

        verify(usuarioRepository, never())
                .delete(any(Usuario.class));

        verify(usuarioRepository, never())
                .deleteById(anyLong());

        verifyNoInteractions(passwordEncoder);

        verifyNoMoreInteractions(usuarioRepository);
    }

    @Test
    void deveCarregarUsuarioParaAutenticacaoComSucesso() {

        // Arrange
        Usuario funcionario = criarUsuario(
                1L,
                "Funcionário Teste",
                "funcionario.teste",
                "senha-codificada",
                PerfilUsuario.FUNCIONARIO,
                true,
                3L
        );

        when(usuarioRepository.findByUsername("funcionario.teste"))
                .thenReturn(Optional.of(funcionario));

        // Act
        UserDetails resultado =
                usuarioService.loadUserByUsername(
                        "funcionario.teste"
                );

        // Assert
        assertNotNull(resultado);

        UsuarioDetails usuarioDetails = assertInstanceOf(
                UsuarioDetails.class,
                resultado
        );

        assertEquals(1L, usuarioDetails.getId());

        assertEquals(
                "Funcionário Teste",
                usuarioDetails.getNome()
        );

        assertEquals(
                "funcionario.teste",
                usuarioDetails.getUsername()
        );

        assertEquals(
                "senha-codificada",
                usuarioDetails.getPassword()
        );

        assertEquals(
                PerfilUsuario.FUNCIONARIO,
                usuarioDetails.getPerfil()
        );

        assertTrue(usuarioDetails.getAtivo());

        assertEquals(3L, usuarioDetails.getVersaoToken());

        assertTrue(usuarioDetails.isEnabled());
        assertTrue(usuarioDetails.isAccountNonExpired());
        assertTrue(usuarioDetails.isAccountNonLocked());
        assertTrue(usuarioDetails.isCredentialsNonExpired());

        assertEquals(
                1,
                usuarioDetails.getAuthorities().size()
        );

        assertEquals(
                "ROLE_FUNCIONARIO",
                usuarioDetails.getAuthorities()
                        .iterator()
                        .next()
                        .getAuthority()
        );

        verify(usuarioRepository)
                .findByUsername("funcionario.teste");

        verifyNoInteractions(passwordEncoder);

        verifyNoMoreInteractions(usuarioRepository);
    }

    @Test
    void deveLancarExcecaoAoCarregarUsuarioInexistente() {

        // Arrange
        when(usuarioRepository.findByUsername("inexistente"))
                .thenReturn(Optional.empty());

        // Act e Assert
        UsernameNotFoundException exception = assertThrows(
                UsernameNotFoundException.class,
                () -> usuarioService.loadUserByUsername(
                        "inexistente"
                )
        );

        assertEquals(
                "Usuário não encontrado.",
                exception.getMessage()
        );

        verify(usuarioRepository)
                .findByUsername("inexistente");

        verify(usuarioRepository, never())
                .save(any(Usuario.class));

        verifyNoInteractions(passwordEncoder);

        verifyNoMoreInteractions(usuarioRepository);
    }
}