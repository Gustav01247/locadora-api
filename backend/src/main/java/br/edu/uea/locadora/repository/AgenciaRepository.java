package br.edu.uea.locadora.repository;

import br.edu.uea.locadora.model.Agencia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AgenciaRepository extends JpaRepository<Agencia, Long> {

    List<Agencia> findByAtivaTrueOrderByCodigoAsc();

    Optional<Agencia> findFirstByAtivaTrueOrderByCodigoAsc();

    boolean existsByNomeIgnoreCase(String nome);
}
