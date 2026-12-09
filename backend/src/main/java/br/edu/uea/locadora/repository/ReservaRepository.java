package br.edu.uea.locadora.repository;

import br.edu.uea.locadora.model.Reserva;
import br.edu.uea.locadora.model.enums.StatusReserva;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReservaRepository extends JpaRepository<Reserva, Long>, JpaSpecificationExecutor<Reserva> {

    @Override
    @EntityGraph(attributePaths = {"cliente", "veiculo", "veiculo.categoria", "agenciaRetirada", "agenciaDevolucao"})
    Page<Reserva> findAll(Specification<Reserva> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"cliente", "veiculo", "veiculo.categoria", "agenciaRetirada", "agenciaDevolucao"})
    Optional<Reserva> findById(Long id);

    @Query("SELECT COALESCE(SUM(r.valorTotal), 0) FROM Reserva r WHERE r.status = :status")
    BigDecimal somarValorTotalPorStatus(@Param("status") StatusReserva status);

    long countByStatusAndDataDevolucao(StatusReserva status, LocalDate dataDevolucao);

    long countByStatusAndDataDevolucaoBefore(StatusReserva status, LocalDate dataLimite);

    @EntityGraph(attributePaths = {"cliente", "veiculo", "veiculo.categoria", "agenciaRetirada", "agenciaDevolucao"})
    List<Reserva> findTop10ByStatusAndDataDevolucaoLessThanEqualOrderByDataDevolucaoAsc(
            StatusReserva status,
            LocalDate dataLimite
    );

    @Query("""
        SELECT COUNT(r) > 0 FROM Reserva r
        WHERE r.veiculo.codigo = :veiculoCodigo
          AND r.status IN :statuses
          AND r.dataRetirada < :dataDevolucao
          AND r.dataDevolucao > :dataRetirada
    """)
    boolean existsOverlappingReservation(
        @Param("veiculoCodigo") Long veiculoCodigo,
        @Param("statuses") Collection<StatusReserva> statuses,
        @Param("dataRetirada") LocalDate dataRetirada,
        @Param("dataDevolucao") LocalDate dataDevolucao
    );
}
