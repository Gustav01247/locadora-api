package br.edu.uea.locadora.repository;

import br.edu.uea.locadora.model.Pagamento;
import br.edu.uea.locadora.model.enums.StatusPagamento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface PagamentoRepository extends JpaRepository<Pagamento, Long> {

    List<Pagamento> findByReservaCodigo(Long reservaCodigo);

    Page<Pagamento> findByReservaClienteCodigo(Long clienteCodigo, Pageable pageable);

    @Query("SELECT COALESCE(SUM(p.valor), 0) FROM Pagamento p WHERE p.status = br.edu.uea.locadora.model.enums.StatusPagamento.APROVADO")
    BigDecimal somarFaturamentoAprovado();

    long countByStatus(StatusPagamento status);
}
