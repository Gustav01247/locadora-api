package br.edu.uea.locadora.service;

import br.edu.uea.locadora.model.Categoria;
import br.edu.uea.locadora.model.Cliente;
import br.edu.uea.locadora.model.Pagamento;
import br.edu.uea.locadora.model.Reserva;
import br.edu.uea.locadora.model.Veiculo;
import br.edu.uea.locadora.model.enums.FormaPagamento;
import br.edu.uea.locadora.model.enums.StatusPagamento;
import br.edu.uea.locadora.model.enums.StatusReserva;
import br.edu.uea.locadora.model.enums.StatusVeiculo;
import br.edu.uea.locadora.repository.PagamentoRepository;
import br.edu.uea.locadora.repository.ReservaRepository;
import br.edu.uea.locadora.service.exception.RegraDeNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PagamentoServiceTest {

    @Mock
    private PagamentoRepository pagamentoRepository;

    @Mock
    private ReservaService reservaService;

    @Mock
    private ReservaRepository reservaRepository;

    private Clock clock;
    private PagamentoService pagamentoService;

    private Reserva reservaPendente;
    private Veiculo veiculo;

    @BeforeEach
    void setUp() {
        clock = Clock.fixed(Instant.parse("2026-11-29T14:00:00Z"), ZoneId.of("America/Manaus"));
        pagamentoService = new PagamentoService(pagamentoRepository, reservaService, reservaRepository, clock);

        veiculo = Veiculo.builder()
                .codigo(10L)
                .placa("ABC1D23")
                .status(StatusVeiculo.DISPONIVEL)
                .categoria(Categoria.builder().valorDiaria(new BigDecimal("100.00")).build())
                .build();

        reservaPendente = Reserva.builder()
                .codigo(1L)
                .dataReserva(LocalDate.now(clock))
                .dataRetirada(LocalDate.now(clock).plusDays(1))
                .dataDevolucao(LocalDate.now(clock).plusDays(4))
                .valorTotal(new BigDecimal("300.00"))
                .status(StatusReserva.PENDENTE)
                .cliente(Cliente.builder().codigo(5L).ativo(true).build())
                .veiculo(veiculo)
                .build();
    }

    @Test
    @DisplayName("5. Pagamento APROVADO altera status da Reserva para RESERVADA e do Veículo para RESERVADO")
    void deveAlterarStatusDaReservaEVeiculoQuandoPagamentoAprovado() {
        when(reservaService.buscarPorCodigo(1L)).thenReturn(reservaPendente);
        when(pagamentoRepository.save(any(Pagamento.class))).thenAnswer(i -> {
            Pagamento p = i.getArgument(0);
            p.setCodigo(50L);
            return p;
        });

        Pagamento pagamento = pagamentoService.registrarPagamento(
                1L,
                new BigDecimal("300.00"),
                FormaPagamento.PIX,
                StatusPagamento.APROVADO,
                "PIX-998877"
        );

        assertThat(pagamento).isNotNull();
        assertThat(pagamento.getStatus()).isEqualTo(StatusPagamento.APROVADO);
        assertThat(reservaPendente.getStatus()).isEqualTo(StatusReserva.RESERVADA);
        assertThat(veiculo.getStatus()).isEqualTo(StatusVeiculo.RESERVADO);

        verify(reservaRepository).save(reservaPendente);
        verify(pagamentoRepository).save(any(Pagamento.class));
    }

    @Test
    @DisplayName("Deve rejeitar pagamento com valor negativo ou zero")
    void deveRejeitarPagamentoComValorInvalido() {
        assertThatThrownBy(() -> pagamentoService.registrarPagamento(
                1L,
                new BigDecimal("0.00"),
                FormaPagamento.PIX,
                StatusPagamento.APROVADO,
                "PIX-123"
        ))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("O valor do pagamento deve ser estritamente positivo");
    }

    @Test
    @DisplayName("Deve rejeitar pagamento para reserva que não está PENDENTE")
    void deveRejeitarPagamentoParaReservaNaoPendente() {
        reservaPendente.setStatus(StatusReserva.CANCELADA);
        when(reservaService.buscarPorCodigo(1L)).thenReturn(reservaPendente);

        assertThatThrownBy(() -> pagamentoService.registrarPagamento(
                1L,
                new BigDecimal("300.00"),
                FormaPagamento.CARTAO_CREDITO,
                StatusPagamento.APROVADO,
                "CC-9988"
        ))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("Pagamento só pode ser registrado para reservas com status PENDENTE");
    }
}
