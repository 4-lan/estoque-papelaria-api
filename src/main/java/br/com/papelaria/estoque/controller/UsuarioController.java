package br.com.papelaria.estoque.controller;

import br.com.papelaria.estoque.dto.request.UsuarioRequestDto;
import br.com.papelaria.estoque.dto.response.UsuarioResponseDto;
import br.com.papelaria.estoque.dto.update.UsuarioSenhaUpdateDto;
import br.com.papelaria.estoque.dto.update.UsuarioUpdateDto;
import br.com.papelaria.estoque.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UsuarioResponseDto> cadastrarFuncionario(
            @Valid @RequestBody UsuarioRequestDto dto) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(usuarioService.cadastrarFuncionario(dto));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UsuarioResponseDto>> listarUsuarios(){
        return ResponseEntity.ok(usuarioService.listarUsuarios());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UsuarioResponseDto> buscarPorId(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(usuarioService.buscarPorId(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UsuarioResponseDto> atualizarFuncionario(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioUpdateDto dto
    ) {
        return ResponseEntity.ok(
                usuarioService.atualizarFuncionario(id, dto)
        );
    }

    @PatchMapping("/{id}/ativar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> reativarFuncionario(
            @PathVariable Long id
    ) {
        usuarioService.reativarFuncionario(id);

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/desativar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> desativarFuncionario(
            @PathVariable Long id
    ) {
        usuarioService.desativarFuncionario(id);

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/senha")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> redefinirSenhaFuncionario(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioSenhaUpdateDto dto
    ) {

        usuarioService.redefinirSenhaFuncionario(id, dto);

        return ResponseEntity.noContent().build();
    }
}
