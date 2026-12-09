package br.edu.uea.locadora.repository.spec;

import br.edu.uea.locadora.model.ClienteFavorito;
import br.edu.uea.locadora.model.Reserva;
import br.edu.uea.locadora.model.Veiculo;
import br.edu.uea.locadora.model.enums.StatusReserva;
import br.edu.uea.locadora.model.enums.StatusVeiculo;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class VeiculoSpecification {

    public static Specification<Veiculo> comFiltros(Long categoriaCodigo, StatusVeiculo status, String modelo) {
        return comFiltros(categoriaCodigo, status, modelo, false, null, null, null);
    }

    public static Specification<Veiculo> comFiltros(
            Long categoriaCodigo,
            StatusVeiculo status,
            String modelo,
            Boolean apenasFavoritos,
            Long clienteCodigoFavorito
    ) {
        return comFiltros(categoriaCodigo, status, modelo, apenasFavoritos, clienteCodigoFavorito, null, null);
    }

    public static Specification<Veiculo> comFiltros(
            Long categoriaCodigo,
            StatusVeiculo status,
            String modelo,
            Boolean apenasFavoritos,
            Long clienteCodigoFavorito,
            LocalDate dataRetirada,
            LocalDate dataDevolucao
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (categoriaCodigo != null) {
                predicates.add(cb.equal(root.get("categoria").get("codigo"), categoriaCodigo));
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            if (modelo != null && !modelo.trim().isEmpty()) {
                predicates.add(cb.like(cb.lower(root.get("modelo")), "%" + modelo.trim().toLowerCase() + "%"));
            }

            if (Boolean.TRUE.equals(apenasFavoritos)) {
                if (clienteCodigoFavorito == null) {
                    predicates.add(cb.disjunction());
                } else {
                    Subquery<Long> subquery = query.subquery(Long.class);
                    Root<ClienteFavorito> favRoot = subquery.from(ClienteFavorito.class);
                    subquery.select(favRoot.get("veiculo").get("codigo"))
                            .where(cb.equal(favRoot.get("cliente").get("codigo"), clienteCodigoFavorito));
                    predicates.add(root.get("codigo").in(subquery));
                }
            }

            if (dataRetirada != null && dataDevolucao != null) {
                Subquery<Long> conflitoSubquery = query.subquery(Long.class);
                Root<Reserva> reservaRoot = conflitoSubquery.from(Reserva.class);
                conflitoSubquery.select(reservaRoot.get("codigo"))
                        .where(
                                cb.equal(reservaRoot.get("veiculo").get("codigo"), root.get("codigo")),
                                reservaRoot.get("status").in(List.of(
                                        StatusReserva.PENDENTE,
                                        StatusReserva.RESERVADA,
                                        StatusReserva.EM_ANDAMENTO
                                )),
                                cb.lessThan(reservaRoot.get("dataRetirada"), dataDevolucao),
                                cb.greaterThan(reservaRoot.get("dataDevolucao"), dataRetirada)
                        );
                predicates.add(cb.not(cb.exists(conflitoSubquery)));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
