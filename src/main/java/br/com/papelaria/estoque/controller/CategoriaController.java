
package br.com.papelaria.estoque.controller;

import br.com.papelaria.estoque.dto.request.CategoriaRequestDto;
import br.com.papelaria.estoque.dto.response.CategoriaResponseDto;
import br.com.papelaria.estoque.service.CategoriaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/categorias")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class CategoriaController {

    private final CategoriaService categoriaService;

    @PostMapping
    public ResponseEntity<CategoriaResponseDto> criarCategoria(
            @Valid @RequestBody CategoriaRequestDto categoriaRequestDto) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(categoriaService.criarCategoria(categoriaRequestDto));
    }

    @GetMapping
    public ResponseEntity<List<CategoriaResponseDto>> listarCategorias() {

        return ResponseEntity.ok(
                categoriaService.listarCategorias()
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<CategoriaResponseDto> buscarCategoriaPorId(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                categoriaService.buscarCategoriaPorId(id)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletarCategoriaPorId(
            @PathVariable Long id) {

        categoriaService.deletarCategoria(id);

        return ResponseEntity.noContent().build();
    }
}
