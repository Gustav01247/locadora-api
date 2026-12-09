package br.edu.uea.locadora.repository.spec;

import br.edu.uea.locadora.model.Reserva;
import br.edu.uea.locadora.model.enums.StatusReserva;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReservaSpecification {

    public static Specification<Reserva> comFiltros(LocalDate dataInicio, LocalDate dataFim,
                                                   Long clienteCodigo, Long veiculoCodigo, StatusReserva status) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (dataInicio != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("dataRetirada"), dataInicio));
            }

            if (dataFim != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("dataRetirada"), dataFim));
            }

            if (clienteCodigo != null) {
                predicates.add(cb.equal(root.get("cliente").get("codigo"), clienteCodigo));
            }

            if (veiculoCodigo != null) {
                predicates.add(cb.equal(root.get("veiculo").get("codigo"), veiculoCodigo));
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
