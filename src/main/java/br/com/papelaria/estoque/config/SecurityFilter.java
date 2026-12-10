package br.com.papelaria.estoque.config;

import br.com.papelaria.estoque.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Objects;

@Component
@RequiredArgsConstructor
public class SecurityFilter extends OncePerRequestFilter {

    private final TokenService tokenService;
    private final UsuarioRepository usuarioRepository;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String authorizationHeader =
                request.getHeader("Authorization");

        if (authorizationHeader != null
                && authorizationHeader.startsWith("Bearer ")) {

            String token = authorizationHeader.substring(7);

            tokenService.verifyToken(token).ifPresent(userData -> {

                usuarioRepository.findById(userData.id())
                        .ifPresent(usuario -> {

                            boolean usuarioAtivo =
                                    Boolean.TRUE.equals(usuario.getAtivo());

                            boolean versaoValida = Objects.equals(
                                    usuario.getVersaoToken(),
                                    userData.versaoToken()
                            );

                            if (usuarioAtivo && versaoValida) {

                                UsuarioDetails userDetails =
                                        new UsuarioDetails(usuario);

                                userDetails.eraseCredentials();

                                var authentication =
                                        new UsernamePasswordAuthenticationToken(
                                                userDetails,
                                                null,
                                                userDetails.getAuthorities()
                                        );

                                SecurityContextHolder.getContext()
                                        .setAuthentication(authentication);
                            }
                        });
            });
        }

        filterChain.doFilter(request, response);
    }
}