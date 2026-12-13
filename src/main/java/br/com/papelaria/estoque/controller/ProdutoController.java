package br.com.papelaria.estoque.controller;

import br.com.papelaria.estoque.dto.request.ProdutoRequestDto;
import br.com.papelaria.estoque.dto.response.EstoqueResumoResponseDto;
import br.com.papelaria.estoque.dto.response.ProdutoAdminResponseDto;
import br.com.papelaria.estoque.dto.response.ProdutoResponseDto;
import br.com.papelaria.estoque.dto.update.ProdutoUpdateDto;
import br.com.papelaria.estoque.service.ProdutoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/produtos")
@RequiredArgsConstructor
public class ProdutoController {

    private final ProdutoService produtoService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProdutoResponseDto> criarProduto(@Valid @RequestBody ProdutoRequestDto produtoRequestDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(produtoService.criarProduto(produtoRequestDto));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FUNCIONARIO')")
    public ResponseEntity<List<ProdutoResponseDto>> listarProdutos() {
        return ResponseEntity.ok(produtoService.listarProdutos());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FUNCIONARIO')")
    public ResponseEntity<ProdutoResponseDto> buscarProdutoPorId(@PathVariable Long id) {
        return ResponseEntity.ok(produtoService.buscarProdutoPorId(id));
    }

    @GetMapping("/estoque-baixo")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ProdutoResponseDto>> listarProdutosComEstoqueBaixo() {
        return ResponseEntity.ok(
                produtoService.listarProdutosComEstoqueBaixo()
        );
    }

    @GetMapping("/buscar")
    @PreAuthorize("hasAnyRole('ADMIN', 'FUNCIONARIO')")
    public ResponseEntity<List<ProdutoResponseDto>> buscarProdutosPorNome(
            @RequestParam String nome) {

        return ResponseEntity.ok(
                produtoService.buscarProdutosPorNome(nome)
        );
    }

    @GetMapping("/categoria/{categoriaId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FUNCIONARIO')")
    public ResponseEntity<List<ProdutoResponseDto>> buscarProdutosPorCategoriaId(
            @PathVariable Long categoriaId) {
        return ResponseEntity.ok(
                produtoService.buscarProdutosPorCategoria(categoriaId)
        );
    }

    @GetMapping("/resumo-estoque")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EstoqueResumoResponseDto> gerarResumoEstoque() {
        return ResponseEntity.ok(
                produtoService.gerarResumoEstoque()
        );
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProdutoResponseDto> atualizarProduto(@PathVariable Long id, @Valid @RequestBody ProdutoUpdateDto produtoDto) {
        return ResponseEntity.ok(produtoService.atualizarProduto(id, produtoDto));
    }

    @PatchMapping("/{id}/desativar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> desativarProduto(@PathVariable Long id) {
        produtoService.desativarProduto(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProdutoAdminResponseDto> buscarProdutoAdminPorId(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                produtoService.buscarProdutoAdminPorId(id)
        );
    }
}
