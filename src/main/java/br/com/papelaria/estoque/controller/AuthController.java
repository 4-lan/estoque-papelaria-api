package br.com.papelaria.estoque.controller;

import br.com.papelaria.estoque.config.TokenService;
import br.com.papelaria.estoque.config.UsuarioDetails;
import br.com.papelaria.estoque.dto.request.LoginRequestDto;
import br.com.papelaria.estoque.dto.response.LoginResponseDto;
import br.com.papelaria.estoque.util.SenhaValidator;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDto> login(
            @RequestBody @Valid LoginRequestDto dto
    ) {

        SenhaValidator.validar(dto.senha());

        var authenticationToken =
                new UsernamePasswordAuthenticationToken(
                        dto.username(),
                        dto.senha()
                );

        var authentication =
                authenticationManager.authenticate(authenticationToken);

        UsuarioDetails usuario =
                (UsuarioDetails) authentication.getPrincipal();

        String token = tokenService.generateToken(usuario);

        return ResponseEntity.ok(
                new LoginResponseDto(token, "Bearer")
        );
    }
}