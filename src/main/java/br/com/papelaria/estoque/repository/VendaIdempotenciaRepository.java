package br.com.papelaria.estoque.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class VendaIdempotenciaRepository {

    private final JdbcTemplate jdbcTemplate;

    @Transactional(propagation = Propagation.MANDATORY)
    public void bloquearChave(UUID chaveIdempotencia) {

        if (chaveIdempotencia == null) {
            throw new IllegalArgumentException(
                    "A chave de idempotência é obrigatória."
            );
        }

        long identificadorBloqueio =
                chaveIdempotencia.getMostSignificantBits()
                        ^ chaveIdempotencia.getLeastSignificantBits();

        jdbcTemplate.query(
                "SELECT pg_advisory_xact_lock(?)",
                preparedStatement -> {
                    preparedStatement.setLong(
                            1,
                            identificadorBloqueio
                    );
                },
                resultSet -> {
                    resultSet.next();
                    return null;
                }
        );
    }
}