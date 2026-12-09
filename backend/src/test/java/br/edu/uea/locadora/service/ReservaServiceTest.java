package br.edu.uea.locadora.service;

import br.edu.uea.locadora.model.Categoria;
import br.edu.uea.locadora.model.Cliente;
import br.edu.uea.locadora.model.Endereco;
import br.edu.uea.locadora.model.Reserva;
import br.edu.uea.locadora.model.Veiculo;
import br.edu.uea.locadora.model.enums.StatusReserva;
import br.edu.uea.locadora.model.enums.StatusVeiculo;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservaServiceTest {

    @Mock
    private ReservaRepository reservaRepository;

    @Mock
    private ClienteService clienteService;

    @Mock
    private VeiculoService veiculoService;

    private Clock clock;
    private ReservaService reservaService;

    private static final ZoneId ZONE_MANAUS = ZoneId.of("America/Manaus");
    // 2026-11-29 10:00:00 em Manaus (UTC-4)
    private static final Instant FIXED_INSTANT = Instant.parse("2026-11-29T14:00:00Z");

    private Cliente clienteAtivo;
    private Cliente clienteInativo;
    private Veiculo veiculoDisponivel;
    private Categoria categoria;

    @BeforeEach
    void setUp() {
        clock = Clock.fixed(FIXED_INSTANT, ZONE_MANAUS);
        reservaService = new ReservaService(reservaRepository, clienteService, veiculoService, clock);

        categoria = Categoria.builder()
                .codigo(1L)
                .nome("Compacto")
                .valorDiaria(new BigDecimal("100.00"))
                .build();

        veiculoDisponivel = Veiculo.builder()
                .codigo(10L)
                .placa("ABC1D23")
                .modelo("Onix")
                .marca("Chevrolet")
                .ano(2024)
                .status(StatusVeiculo.DISPONIVEL)
                .categoria(categoria)
                .build();

        clienteAtivo = Cliente.builder()
                .codigo(5L)
                .nome("Maria Silva")
                .cnh("11122233344")
                .telefone("(92) 98888-7777")
                .ativo(true)
                .endereco(Endereco.builder().cidade("Manaus").estado("AM").build())
                .build();

        clienteInativo = Cliente.builder()
                .codigo(6L)
                .nome("João Inativo")
                .cnh("55566677788")
                .telefone("(92) 97777-6666")
                .ativo(false)
                .endereco(Endereco.builder().cidade("Manaus").estado("AM").build())
                .build();
    }

    @Test
    @DisplayName("1. Deve rejeitar reserva quando o cliente estiver inativo")
    void deveLancarExcecaoQuandoClienteEstiverInativo() {
        when(clienteService.buscarPorCodigo(6L)).thenReturn(clienteInativo);

        LocalDate dataRetirada = LocalDate.now(clock).plusDays(1);
        LocalDate dataDevolucao = LocalDate.now(clock).plusDays(5);

        assertThatThrownBy(() -> reservaService.criarReserva(6L, 10L, dataRetirada, dataDevolucao))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("Cliente inativo não pode realizar novas reservas");

        verify(veiculoService, never()).buscarPorCodigo(any());
        verify(reservaRepository, never()).save(any());
    }

    @Test
    @DisplayName("2. Deve rejeitar reserva quando houver conflito de datas para o mesmo veículo")
    void deveLancarExcecaoQuandoHouverConflitoDeDatasParaVeiculo() {
        LocalDate dataRetirada = LocalDate.now(clock).plusDays(2);
        LocalDate dataDevolucao = LocalDate.now(clock).plusDays(6);

        when(clienteService.buscarPorCodigo(5L)).thenReturn(clienteAtivo);
        when(veiculoService.buscarPorCodigo(10L)).thenReturn(veiculoDisponivel);
        when(reservaRepository.existsOverlappingReservation(
                eq(10L),
                eq(List.of(StatusReserva.PENDENTE, StatusReserva.RESERVADA, StatusReserva.EM_ANDAMENTO)),
                eq(dataRetirada),
                eq(dataDevolucao)
        )).thenReturn(true);

        assertThatThrownBy(() -> reservaService.criarReserva(5L, 10L, dataRetirada, dataDevolucao))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("O veículo já possui reserva conflitante para o período selecionado");

        verify(reservaRepository, never()).save(any());
    }

    @Test
    @DisplayName("3. Deve rejeitar reserva com data de retirada retroativa considerando Clock America/Manaus")
    void deveLancarExcecaoQuandoDataRetiradaForRetroativa() {
        LocalDate dataAtualManaus = LocalDate.now(clock); // 2026-11-29
        LocalDate dataRetroativa = dataAtualManaus.minusDays(1); // 2026-11-28
        LocalDate dataDevolucao = dataAtualManaus.plusDays(3);

        when(clienteService.buscarPorCodigo(5L)).thenReturn(clienteAtivo);

        assertThatThrownBy(() -> reservaService.criarReserva(5L, 10L, dataRetroativa, dataDevolucao))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("A data de retirada não pode ser retroativa");

        verify(reservaRepository, never()).save(any());
    }

    @Test
    @DisplayName("4. Deve criar reserva com sucesso calculando valor total por diárias da categoria")
    void deveCriarReservaComSucessoECalcularValorTotal() {
        LocalDate dataRetirada = LocalDate.now(clock).plusDays(1); // 2026-11-30
        LocalDate dataDevolucao = LocalDate.now(clock).plusDays(5); // 2026-12-04 (4 diárias)

        when(clienteService.buscarPorCodigo(5L)).thenReturn(clienteAtivo);
        when(veiculoService.buscarPorCodigo(10L)).thenReturn(veiculoDisponivel);
        when(reservaRepository.existsOverlappingReservation(eq(10L), any(), eq(dataRetirada), eq(dataDevolucao)))
                .thenReturn(false);

        when(reservaRepository.save(any(Reserva.class))).thenAnswer(invocation -> {
            Reserva r = invocation.getArgument(0);
            r.setCodigo(100L);
            return r;
        });

        Reserva criada = reservaService.criarReserva(5L, 10L, dataRetirada, dataDevolucao);

        assertThat(criada).isNotNull();
        assertThat(criada.getStatus()).isEqualTo(StatusReserva.PENDENTE);
        // 4 dias * 100.00 = 400.00
        assertThat(criada.getValorTotal()).isEqualByComparingTo(new BigDecimal("400.00"));
        assertThat(criada.getCliente()).isEqualTo(clienteAtivo);
        assertThat(criada.getVeiculo()).isEqualTo(veiculoDisponivel);
        verify(reservaRepository).save(any(Reserva.class));
    }

    @Test
    @DisplayName("5. Deve cancelar reserva PENDENTE exigindo justificativa e liberando veículo")
    void deveCancelarReservaPendenteComJustificativa() {
        Reserva reservaPendente = Reserva.builder()
                .codigo(100L)
                .status(StatusReserva.PENDENTE)
                .veiculo(veiculoDisponivel)
                .build();

        when(reservaRepository.findById(100L)).thenReturn(java.util.Optional.of(reservaPendente));
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(i -> i.getArgument(0));

        Reserva cancelada = reservaService.cancelar(100L, "Motivo pessoal");

        assertThat(cancelada.getStatus()).isEqualTo(StatusReserva.CANCELADA);
        assertThat(cancelada.getMotivoCancelamento()).isEqualTo("Motivo pessoal");
    }

    @Test
    @DisplayName("6. Deve rejeitar cancelamento sem justificativa ou para reserva em andamento")
    void deveRejeitarCancelamentoInvalido() {
        Reserva reservaAndamento = Reserva.builder()
                .codigo(200L)
                .status(StatusReserva.EM_ANDAMENTO)
                .veiculo(veiculoDisponivel)
                .build();

        when(reservaRepository.findById(200L)).thenReturn(java.util.Optional.of(reservaAndamento));

        // Sem justificativa
        assertThatThrownBy(() -> reservaService.cancelar(200L, "   "))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("A justificativa de cancelamento é obrigatória");

        // Status não elegível
        assertThatThrownBy(() -> reservaService.cancelar(200L, "Imprevisto"))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("Apenas reservas com status PENDENTE ou RESERVADA podem ser canceladas");
    }
}
