package br.com.papelaria.estoque.service;

import br.com.papelaria.estoque.dto.request.CategoriaRequestDto;
import br.com.papelaria.estoque.dto.response.CategoriaResponseDto;
import br.com.papelaria.estoque.entity.Categoria;
import br.com.papelaria.estoque.exception.CategoryNotFoundException;
import br.com.papelaria.estoque.repository.CategoriaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;

    public CategoriaResponseDto criarCategoria(CategoriaRequestDto categoriaDto) {

        Categoria novaCategoria = Categoria.builder()
                .nome(categoriaDto.nome())
                .descricao(categoriaDto.descricao())
                .build();

        Categoria categoriaSalva = categoriaRepository.save(novaCategoria);

        return new CategoriaResponseDto(
                categoriaSalva.getId(),
                categoriaSalva.getNome(),
                categoriaSalva.getDescricao()
        );
    }

    public List<CategoriaResponseDto> listarCategorias() {
        return categoriaRepository.findAll()
                .stream()
                .map(categoria -> new CategoriaResponseDto(
                        categoria.getId(),
                        categoria.getNome(),
                        categoria.getDescricao()
                ))
                .toList();
    }

    public CategoriaResponseDto buscarCategoriaPorId(Long id) {
        Categoria categoria = categoriaRepository.findById(id).orElseThrow(() -> new
                CategoryNotFoundException("Categoria com o id: " + id + " não encontrada."));

        return new CategoriaResponseDto(
                categoria.getId(),
                categoria.getNome(),
                categoria.getDescricao()
        );
    }

    public void deletarCategoria(Long id) {
        Categoria categoria = categoriaRepository.findById(id)
                .orElseThrow(() -> new CategoryNotFoundException("Categoria com o id: " + id + " não encontrada."));
        categoriaRepository.delete(categoria);
    }
}
