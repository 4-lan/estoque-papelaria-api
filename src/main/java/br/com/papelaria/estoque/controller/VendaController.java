package br.com.papelaria.estoque.controller;

import br.com.papelaria.estoque.dto.request.CancelamentoVendaRequestDto;
import br.com.papelaria.estoque.dto.request.VendaRequestDto;
import br.com.papelaria.estoque.dto.response.ResumoVendasResponseDto;
import br.com.papelaria.estoque.dto.response.VendaRegistroResultadoDto;
import br.com.papelaria.estoque.dto.response.VendaResponseDto;
import br.com.papelaria.estoque.entity.enums.StatusVenda;
import br.com.papelaria.estoque.service.ResumoVendaService;
import br.com.papelaria.estoque.service.VendaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/vendas")
@RequiredArgsConstructor
public class VendaController {

    private final VendaService vendaService;
    private final ResumoVendaService resumoVendaService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FUNCIONARIO')")
    public ResponseEntity<VendaResponseDto> registrarVenda(

            @RequestHeader("Idempotency-Key")
            String chaveIdempotencia,

            @RequestBody @Valid
            VendaRequestDto dto

    ) {

        VendaRegistroResultadoDto resultado =
                vendaService.registrarVenda(
                        dto,
                        chaveIdempotencia
                );

        HttpStatus status = resultado.novaVenda()
                ? HttpStatus.CREATED
                : HttpStatus.OK;

        return ResponseEntity
                .status(status)
                .body(resultado.venda());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<VendaResponseDto> buscarVendaPorId(
            @PathVariable Long id
    ) {

        return ResponseEntity.ok(
                vendaService.buscarVendaPorId(id)
        );
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<VendaResponseDto>> listarVendas(

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dataInicial,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dataFinal,

            @RequestParam(required = false)
            Long usuarioId,

            @RequestParam(required = false)
            StatusVenda status,

            @PageableDefault(
                    size = 10,
                    sort = {"dataHora", "id"},
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {

        return ResponseEntity.ok(
                vendaService.listarVendasComFiltros(
                        dataInicial,
                        dataFinal,
                        usuarioId,
                        status,
                        pageable
                )
        );
    }

    @GetMapping("/periodo")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<VendaResponseDto>> listarVendasPorPeriodo(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dataInicial,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dataFinal,

            @PageableDefault(
                    size = 10,
                    sort = {"dataHora", "id"},
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {

        return ResponseEntity.ok(
                vendaService.listarVendasPorPeriodo(
                        dataInicial,
                        dataFinal,
                        pageable
                )
        );
    }

    @GetMapping("/usuario/{usuarioId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<VendaResponseDto>> listarVendasPorUsuario(

            @PathVariable Long usuarioId,

            @PageableDefault(
                    size = 10,
                    sort = {"dataHora", "id"},
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {

        return ResponseEntity.ok(
                vendaService.listarVendasPorUsuario(
                        usuarioId,
                        pageable
                )
        );
    }

    @PatchMapping("/{id}/cancelar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<VendaResponseDto> cancelarVenda(

            @PathVariable Long id,

            @RequestBody @Valid
            CancelamentoVendaRequestDto dto
    ) {

        return ResponseEntity.ok(
                vendaService.cancelarVenda(id, dto)
        );
    }

    @GetMapping("/resumo")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ResumoVendasResponseDto> buscarResumoFinanceiro(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dataInicial,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dataFinal
    ) {

        return ResponseEntity.ok(
                resumoVendaService.buscarResumoFinanceiro(
                        dataInicial,
                        dataFinal
                )
        );
    }
}