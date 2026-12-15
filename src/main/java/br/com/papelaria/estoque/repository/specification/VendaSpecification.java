package br.com.papelaria.estoque.repository.specification;

import br.com.papelaria.estoque.entity.Venda;
import br.com.papelaria.estoque.entity.enums.StatusVenda;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;

public final class VendaSpecification {

    private VendaSpecification() {
    }

    public static Specification<Venda> comDataInicial(
            LocalDateTime inicio
    ) {
        return (root, query, cb) ->
                inicio == null
                        ? cb.conjunction()
                        : cb.greaterThanOrEqualTo(
                        root.<LocalDateTime>get("dataHora"),
                        inicio
                );
    }

    public static Specification<Venda> comDataFinal(
            LocalDateTime fim
    ) {
        return (root, query, cb) ->
                fim == null
                        ? cb.conjunction()
                        : cb.lessThan(
                        root.<LocalDateTime>get("dataHora"),
                        fim
                );
    }

    public static Specification<Venda> comUsuario(
            Long usuarioId
    ) {
        return (root, query, cb) ->
                usuarioId == null
                        ? cb.conjunction()
                        : cb.equal(
                        root.get("usuario").get("id"),
                        usuarioId
                );
    }

    public static Specification<Venda> comStatus(
            StatusVenda status
    ) {
        return (root, query, cb) ->
                status == null
                        ? cb.conjunction()
                        : cb.equal(
                        root.get("status"),
                        status
                );
    }
}