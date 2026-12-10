package br.com.papelaria.estoque.controller;

import br.com.papelaria.estoque.dto.request.AjusteEstoqueRequestDto;
import br.com.papelaria.estoque.dto.request.MovimentacaoRequestDto;
import br.com.papelaria.estoque.dto.response.MovimentacaoResponseDto;
import br.com.papelaria.estoque.service.MovimentacaoEstoqueService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/movimentacoes")
@RequiredArgsConstructor
public class MovimentacaoEstoqueController {

    private final MovimentacaoEstoqueService movimentacaoService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FUNCIONARIO')")
    public ResponseEntity<MovimentacaoResponseDto> registrarMovimentacao(
            @Valid @RequestBody MovimentacaoRequestDto movimentacaoRequestDto
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(movimentacaoService.registrarMovimentacao(movimentacaoRequestDto));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<MovimentacaoResponseDto>> listarMovimentacoes() {
        return ResponseEntity.ok(movimentacaoService.listarMovimentacoes());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MovimentacaoResponseDto> buscarMovimentacaoPorId(@PathVariable Long id) {
        return ResponseEntity.ok(movimentacaoService.buscarMovimentacaoPorId(id));
    }

    @GetMapping("/produto/{produtoId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<MovimentacaoResponseDto>> listarMovimentacoesPorProduto(
            @PathVariable Long produtoId) {

        return ResponseEntity.ok(
                movimentacaoService.listarMovimentacoesPorProduto(produtoId)
        );
    }

    @GetMapping("/periodo")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<MovimentacaoResponseDto>> listarMovimentacoesPorPeriodo(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataInicial,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataFinal) {

        return ResponseEntity.ok(
                movimentacaoService.listarMovimentacoesPorPeriodo(
                        dataInicial,
                        dataFinal
                )
        );
    }

    @PatchMapping("/produto/{produtoId}/ajuste")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MovimentacaoResponseDto> ajustarEstoque(
            @PathVariable Long produtoId,
            @Valid @RequestBody AjusteEstoqueRequestDto dto) {

        return ResponseEntity.ok(
                movimentacaoService.ajustarEstoque(
                        produtoId,
                        dto.quantidadeContada(),
                        dto.observacao()
                )
        );
    }
}
