
package br.com.papelaria.estoque.config;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

@Component
public class TokenService {

    @Value("${estoque.security.secret}")
    private String secret;

    public String generateToken(UsuarioDetails usuario) {

        Algorithm algorithm = Algorithm.HMAC256(secret);

        return JWT.create()
                .withClaim("userId", usuario.getId())
                .withClaim("name", usuario.getNome())
                .withClaim("username", usuario.getUsername())
                .withClaim("perfil", usuario.getPerfil().name())
                .withClaim("versaoToken", usuario.getVersaoToken())
                .withExpiresAt(Instant.now().plusSeconds(86400))
                .withIssuedAt(Instant.now())
                .withIssuer("API Estoque")
                .sign(algorithm);
    }

    public Optional<JWTUserData> verifyToken(String token) {

        try {
            Algorithm algorithm = Algorithm.HMAC256(secret);

            DecodedJWT jwt = JWT.require(algorithm)
                    .withIssuer("API Estoque")
                    .withClaimPresence("exp")
                    .build()
                    .verify(token);

            Long id = jwt.getClaim("userId").asLong();
            Long versaoToken = jwt.getClaim("versaoToken").asLong();

            if (id == null || versaoToken == null) {
                return Optional.empty();
            }

            return Optional.of(JWTUserData.builder()
                    .id(id)
                    .versaoToken(versaoToken)
                    .build());

        } catch (JWTVerificationException ex) {
            return Optional.empty();
        }
    }
}
