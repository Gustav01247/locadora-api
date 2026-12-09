package br.edu.uea.locadora.repository;

import br.edu.uea.locadora.model.Veiculo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface VeiculoRepository extends JpaRepository<Veiculo, Long>, JpaSpecificationExecutor<Veiculo> {

    @Override
    @EntityGraph(attributePaths = {"categoria"})
    Page<Veiculo> findAll(Specification<Veiculo> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"categoria"})
    Optional<Veiculo> findById(Long id);

    Optional<Veiculo> findByPlaca(String placa);

    boolean existsByPlaca(String placa);
}
