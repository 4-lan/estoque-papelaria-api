package br.com.papelaria.estoque.service;

import br.com.papelaria.estoque.dto.request.CategoriaRequestDto;
import br.com.papelaria.estoque.dto.response.CategoriaResponseDto;
import br.com.papelaria.estoque.entity.Categoria;
import br.com.papelaria.estoque.exception.CategoryNotFoundException;
import br.com.papelaria.estoque.exception.ConflictException;
import br.com.papelaria.estoque.repository.CategoriaRepository;
import br.com.papelaria.estoque.repository.ProdutoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ProdutoRepository produtoRepository;

    @Transactional
    public CategoriaResponseDto criarCategoria(
            CategoriaRequestDto categoriaDto
    ) {

        String nome = categoriaDto.nome().strip();

        if (categoriaRepository.existsByNome(nome)) {
            throw new ConflictException(
                    "Já existe uma categoria com esse nome."
            );
        }

        Categoria novaCategoria = Categoria.builder()
                .nome(nome)
                .descricao(categoriaDto.descricao())
                .build();

        Categoria categoriaSalva =
                categoriaRepository.save(novaCategoria);

        return converterParaResponse(categoriaSalva);
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponseDto> listarCategorias() {

        return categoriaRepository.findAll()
                .stream()
                .map(this::converterParaResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoriaResponseDto buscarCategoriaPorId(Long id) {

        Categoria categoria = categoriaRepository.findById(id)
                .orElseThrow(() -> new CategoryNotFoundException(
                        "Categoria com o id: " + id + " não encontrada."
                ));

        return converterParaResponse(categoria);
    }

    @Transactional
    public void deletarCategoria(Long id) {

        Categoria categoria = categoriaRepository.findById(id)
                .orElseThrow(() -> new CategoryNotFoundException(
                        "Categoria com o id: " + id + " não encontrada."
                ));

        if (produtoRepository.existsByCategoriaId(id)) {
            throw new ConflictException(
                    "Não é possível excluir uma categoria que possui produtos vinculados."
            );
        }

        categoriaRepository.delete(categoria);
    }

    private CategoriaResponseDto converterParaResponse(
            Categoria categoria
    ) {

        return new CategoriaResponseDto(
                categoria.getId(),
                categoria.getNome(),
                categoria.getDescricao()
        );
    }
}