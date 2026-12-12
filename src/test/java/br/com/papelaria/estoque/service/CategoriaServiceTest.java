package br.com.papelaria.estoque.service;

import br.com.papelaria.estoque.dto.request.CategoriaRequestDto;
import br.com.papelaria.estoque.dto.response.CategoriaResponseDto;
import br.com.papelaria.estoque.entity.Categoria;
import br.com.papelaria.estoque.exception.CategoryNotFoundException;
import br.com.papelaria.estoque.repository.CategoriaRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoriaServiceTest {

    @Mock
    private CategoriaRepository categoriaRepository;

    @InjectMocks
    private CategoriaService categoriaService;

    private Categoria criarCategoria(
            Long id,
            String nome,
            String descricao
    ) {

        Categoria categoria = new Categoria();

        categoria.setId(id);
        categoria.setNome(nome);
        categoria.setDescricao(descricao);

        return categoria;
    }

    @Test
    void deveCriarCategoriaComSucesso() {

        // Arrange
        CategoriaRequestDto dto = new CategoriaRequestDto(
                "Papelaria",
                "Produtos de papelaria."
        );

        when(categoriaRepository.save(any(Categoria.class)))
                .thenAnswer(invocation -> {

                    Categoria categoria = invocation.getArgument(0);

                    categoria.setId(1L);

                    return categoria;
                });

        // Act
        CategoriaResponseDto resultado =
                categoriaService.criarCategoria(dto);

        // Assert
        assertNotNull(resultado);

        assertEquals(1L, resultado.id());
        assertEquals("Papelaria", resultado.nome());
        assertEquals("Produtos de papelaria.", resultado.descricao());

        ArgumentCaptor<Categoria> captor =
                ArgumentCaptor.forClass(Categoria.class);

        verify(categoriaRepository)
                .save(captor.capture());

        Categoria categoriaSalva = captor.getValue();

        assertEquals("Papelaria", categoriaSalva.getNome());

        assertEquals(
                "Produtos de papelaria.",
                categoriaSalva.getDescricao()
        );

        verifyNoMoreInteractions(categoriaRepository);
    }

    @Test
    void deveCriarCategoriaSemDescricao() {

        // Arrange
        CategoriaRequestDto dto = new CategoriaRequestDto(
                "Presentes",
                null
        );

        when(categoriaRepository.save(any(Categoria.class)))
                .thenAnswer(invocation -> {

                    Categoria categoria = invocation.getArgument(0);

                    categoria.setId(1L);

                    return categoria;
                });

        // Act
        CategoriaResponseDto resultado =
                categoriaService.criarCategoria(dto);

        // Assert
        assertNotNull(resultado);

        assertEquals(1L, resultado.id());
        assertEquals("Presentes", resultado.nome());
        assertNull(resultado.descricao());

        ArgumentCaptor<Categoria> captor =
                ArgumentCaptor.forClass(Categoria.class);

        verify(categoriaRepository)
                .save(captor.capture());

        Categoria categoriaSalva = captor.getValue();

        assertEquals("Presentes", categoriaSalva.getNome());
        assertNull(categoriaSalva.getDescricao());

        verifyNoMoreInteractions(categoriaRepository);
    }

    @Test
    void deveListarTodasAsCategoriasComSucesso() {

        // Arrange
        Categoria papelaria = criarCategoria(
                1L,
                "Papelaria",
                "Produtos de papelaria."
        );

        Categoria presentes = criarCategoria(
                2L,
                "Presentes",
                "Produtos para presentes."
        );

        when(categoriaRepository.findAll())
                .thenReturn(List.of(papelaria, presentes));

        // Act
        List<CategoriaResponseDto> resultado =
                categoriaService.listarCategorias();

        // Assert
        assertNotNull(resultado);

        assertEquals(2, resultado.size());

        CategoriaResponseDto primeira = resultado.get(0);

        assertEquals(1L, primeira.id());
        assertEquals("Papelaria", primeira.nome());

        assertEquals(
                "Produtos de papelaria.",
                primeira.descricao()
        );

        CategoriaResponseDto segunda = resultado.get(1);

        assertEquals(2L, segunda.id());
        assertEquals("Presentes", segunda.nome());

        assertEquals(
                "Produtos para presentes.",
                segunda.descricao()
        );

        verify(categoriaRepository).findAll();

        verifyNoMoreInteractions(categoriaRepository);
    }

    @Test
    void deveRetornarListaVaziaQuandoNaoExistiremCategorias() {

        // Arrange
        when(categoriaRepository.findAll())
                .thenReturn(List.of());

        // Act
        List<CategoriaResponseDto> resultado =
                categoriaService.listarCategorias();

        // Assert
        assertNotNull(resultado);

        assertTrue(resultado.isEmpty());

        verify(categoriaRepository).findAll();

        verifyNoMoreInteractions(categoriaRepository);
    }

    @Test
    void deveBuscarCategoriaPorIdComSucesso() {

        // Arrange
        Categoria categoria = criarCategoria(
                1L,
                "Papelaria",
                "Produtos de papelaria."
        );

        when(categoriaRepository.findById(1L))
                .thenReturn(Optional.of(categoria));

        // Act
        CategoriaResponseDto resultado =
                categoriaService.buscarCategoriaPorId(1L);

        // Assert
        assertNotNull(resultado);

        assertEquals(1L, resultado.id());
        assertEquals("Papelaria", resultado.nome());

        assertEquals(
                "Produtos de papelaria.",
                resultado.descricao()
        );

        verify(categoriaRepository)
                .findById(1L);

        verifyNoMoreInteractions(categoriaRepository);
    }

    @Test
    void deveLancarExcecaoAoBuscarCategoriaInexistente() {

        // Arrange
        when(categoriaRepository.findById(999L))
                .thenReturn(Optional.empty());

        // Act e Assert
        CategoryNotFoundException exception = assertThrows(
                CategoryNotFoundException.class,
                () -> categoriaService.buscarCategoriaPorId(999L)
        );

        assertEquals(
                "Categoria com o id: 999 não encontrada.",
                exception.getMessage()
        );

        verify(categoriaRepository)
                .findById(999L);

        verifyNoMoreInteractions(categoriaRepository);
    }

    @Test
    void deveDeletarCategoriaComSucesso() {

        // Arrange
        Categoria categoria = criarCategoria(
                1L,
                "Papelaria",
                "Produtos de papelaria."
        );

        when(categoriaRepository.findById(1L))
                .thenReturn(Optional.of(categoria));

        // Act
        categoriaService.deletarCategoria(1L);

        // Assert
        ArgumentCaptor<Categoria> captor =
                ArgumentCaptor.forClass(Categoria.class);

        verify(categoriaRepository)
                .findById(1L);

        verify(categoriaRepository)
                .delete(captor.capture());

        Categoria categoriaDeletada = captor.getValue();

        assertSame(categoria, categoriaDeletada);

        assertEquals(1L, categoriaDeletada.getId());
        assertEquals("Papelaria", categoriaDeletada.getNome());

        assertEquals(
                "Produtos de papelaria.",
                categoriaDeletada.getDescricao()
        );

        verify(categoriaRepository, never())
                .save(any(Categoria.class));

        verifyNoMoreInteractions(categoriaRepository);
    }

    @Test
    void deveImpedirExclusaoDeCategoriaInexistente() {

        // Arrange
        when(categoriaRepository.findById(999L))
                .thenReturn(Optional.empty());

        // Act e Assert
        CategoryNotFoundException exception = assertThrows(
                CategoryNotFoundException.class,
                () -> categoriaService.deletarCategoria(999L)
        );

        assertEquals(
                "Categoria com o id: 999 não encontrada.",
                exception.getMessage()
        );

        verify(categoriaRepository)
                .findById(999L);

        verify(categoriaRepository, never())
                .delete(any(Categoria.class));

        verify(categoriaRepository, never())
                .deleteById(anyLong());

        verify(categoriaRepository, never())
                .save(any(Categoria.class));

        verifyNoMoreInteractions(categoriaRepository);
    }
}