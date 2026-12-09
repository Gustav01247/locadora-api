package br.edu.uea.locadora.repository;

import br.edu.uea.locadora.model.ClienteFavorito;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClienteFavoritoRepository extends JpaRepository<ClienteFavorito, Long> {

    boolean existsByClienteCodigoAndVeiculoCodigo(Long clienteCodigo, Long veiculoCodigo);

    Optional<ClienteFavorito> findByClienteCodigoAndVeiculoCodigo(Long clienteCodigo, Long veiculoCodigo);

    @EntityGraph(attributePaths = {"veiculo", "veiculo.categoria"})
    List<ClienteFavorito> findByClienteCodigoOrderByDataCadastroDesc(Long clienteCodigo);

    @Query("select cf.veiculo.codigo from ClienteFavorito cf where cf.cliente.codigo = :clienteCodigo order by cf.dataCadastro desc")
    List<Long> findVeiculoCodigosByClienteCodigo(@Param("clienteCodigo") Long clienteCodigo);

    void deleteByClienteCodigoAndVeiculoCodigo(Long clienteCodigo, Long veiculoCodigo);

    void deleteByVeiculoCodigo(Long veiculoCodigo);

    void deleteByClienteCodigo(Long clienteCodigo);
}
