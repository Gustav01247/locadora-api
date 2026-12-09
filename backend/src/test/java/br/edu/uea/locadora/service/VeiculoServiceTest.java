package br.edu.uea.locadora.service;

import br.edu.uea.locadora.model.Categoria;
import br.edu.uea.locadora.model.Veiculo;
import br.edu.uea.locadora.model.enums.StatusVeiculo;
import br.edu.uea.locadora.repository.VeiculoRepository;
import br.edu.uea.locadora.service.exception.RegraDeNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VeiculoServiceTest {

    @Mock
    private VeiculoRepository veiculoRepository;

    @Mock
    private CategoriaService categoriaService;

    @InjectMocks
    private VeiculoService veiculoService;

    private Categoria categoria;
    private Veiculo veiculoExistente;

    @BeforeEach
    void setUp() {
        categoria = Categoria.builder()
                .codigo(1L)
                .nome("Econômico")
                .valorDiaria(new BigDecimal("149.90"))
                .build();

        veiculoExistente = Veiculo.builder()
                .codigo(10L)
                .placa("ABC1D23")
                .modelo("Onix")
                .marca("Chevrolet")
                .ano(2025)
                .status(StatusVeiculo.DISPONIVEL)
                .categoria(categoria)
                .build();
    }

    @Test
    void deveAtualizarStatusEDadosDoVeiculoQuandoValido() {
        when(veiculoRepository.findById(10L)).thenReturn(Optional.of(veiculoExistente));
        when(categoriaService.buscarPorCodigo(1L)).thenReturn(categoria);
        when(veiculoRepository.save(any(Veiculo.class))).thenAnswer(inv -> inv.getArgument(0));

        Veiculo dados = Veiculo.builder()
                .placa("ABC1D23")
                .modelo("Onix Plus")
                .marca("Chevrolet")
                .ano(2026)
                .status(StatusVeiculo.INATIVO)
                .categoria(Categoria.builder().codigo(1L).build())
                .build();

        Veiculo atualizado = veiculoService.atualizar(10L, dados);

        assertThat(atualizado.getModelo()).isEqualTo("Onix Plus");
        assertThat(atualizado.getAno()).isEqualTo(2026);
        assertThat(atualizado.getStatus()).isEqualTo(StatusVeiculo.INATIVO);
    }

    @Test
    void deveRejeitarAtualizacaoComPlacaDuplicada() {
        when(veiculoRepository.findById(10L)).thenReturn(Optional.of(veiculoExistente));
        when(veiculoRepository.existsByPlaca("XYZ9K88")).thenReturn(true);

        Veiculo dados = Veiculo.builder()
                .placa("XYZ9K88")
                .modelo("Onix")
                .marca("Chevrolet")
                .ano(2025)
                .status(StatusVeiculo.DISPONIVEL)
                .categoria(Categoria.builder().codigo(1L).build())
                .build();

        assertThatThrownBy(() -> veiculoService.atualizar(10L, dados))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("XYZ9K88");
    }
}
