package br.edu.uea.locadora.service;

import br.edu.uea.locadora.dto.VistoriaRequestDTO;
import br.edu.uea.locadora.model.Agencia;
import br.edu.uea.locadora.model.Cliente;
import br.edu.uea.locadora.model.Reserva;
import br.edu.uea.locadora.model.Veiculo;
import br.edu.uea.locadora.model.Vistoria;
import br.edu.uea.locadora.model.enums.StatusReserva;
import br.edu.uea.locadora.model.enums.StatusVeiculo;
import br.edu.uea.locadora.repository.ReservaRepository;
import br.edu.uea.locadora.service.exception.RecursoNaoEncontradoException;
import br.edu.uea.locadora.service.exception.RegraDeNegocioException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReservaService {

    private static final LocalTime HORA_PADRAO = LocalTime.of(9, 0);
    private static final int TOLERANCIA_HORAS_DEVOLUCAO = 3;

    private final ReservaRepository reservaRepository;
    private final ClienteService clienteService;
    private final VeiculoService veiculoService;
    private final AgenciaService agenciaService;
    private final Clock clock;

    @Autowired
    public ReservaService(
            ReservaRepository reservaRepository,
            ClienteService clienteService,
            VeiculoService veiculoService,
            AgenciaService agenciaService,
            Clock clock
    ) {
        this.reservaRepository = reservaRepository;
        this.clienteService = clienteService;
        this.veiculoService = veiculoService;
        this.agenciaService = agenciaService;
        this.clock = clock;
    }

    /** Construtor retrocompatível utilizado em testes unitários sem mock de Agência. */
    public ReservaService(
            ReservaRepository reservaRepository,
            ClienteService clienteService,
            VeiculoService veiculoService,
            Clock clock
    ) {
        this(reservaRepository, clienteService, veiculoService, null, clock);
    }

    public Reserva buscarPorCodigo(Long codigo) {
        return reservaRepository.findById(codigo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Reserva não encontrada com o código: " + codigo));
    }

    public List<Reserva> listarTodos() {
        return reservaRepository.findAll();
    }

    public org.springframework.data.domain.Page<Reserva> listar(org.springframework.data.jpa.domain.Specification<Reserva> spec, org.springframework.data.domain.Pageable pageable) {
        return reservaRepository.findAll(spec, pageable);
    }

    @Transactional
    public Reserva criarReserva(Long clienteCodigo, Long veiculoCodigo, LocalDate dataRetirada, LocalDate dataDevolucao) {
        return criarReserva(clienteCodigo, veiculoCodigo, dataRetirada, dataDevolucao, null, null, null, null);
    }

    @Transactional
    public Reserva criarReserva(
            Long clienteCodigo,
            Long veiculoCodigo,
            LocalDate dataRetirada,
            LocalDate dataDevolucao,
            LocalTime horaRetiradaInformada,
            LocalTime horaDevolucaoInformada,
            Long agenciaRetiradaCodigo,
            Long agenciaDevolucaoCodigo
    ) {
        // Validação 1: Cliente deve existir e estar ativo
        Cliente cliente = clienteService.buscarPorCodigo(clienteCodigo);
        if (Boolean.FALSE.equals(cliente.getAtivo())) {
            throw new RegraDeNegocioException("Cliente inativo não pode realizar novas reservas.");
        }

        // Validação 3: dataRetirada deve ser >= data atual e < dataDevolucao
        LocalDate dataAtual = LocalDate.now(clock);
        if (dataRetirada.isBefore(dataAtual)) {
            throw new RegraDeNegocioException("A data de retirada não pode ser retroativa. Data atual (" + clock.getZone() + "): " + dataAtual);
        }
        if (!dataRetirada.isBefore(dataDevolucao)) {
            throw new RegraDeNegocioException("A data de retirada deve ser estritamente anterior à data de devolução.");
        }

        LocalTime horaRetirada = horaRetiradaInformada != null ? horaRetiradaInformada : HORA_PADRAO;
        LocalTime horaDevolucao = horaDevolucaoInformada != null ? horaDevolucaoInformada : horaRetirada;

        Agencia agenciaRetirada = resolverAgencia(agenciaRetiradaCodigo, true);
        Agencia agenciaDevolucao = agenciaDevolucaoCodigo != null
                ? resolverAgencia(agenciaDevolucaoCodigo, false)
                : agenciaRetirada;

        validarHorarioAgencia(agenciaRetirada, horaRetirada, "retirada");
        validarHorarioAgencia(agenciaDevolucao, horaDevolucao, "devolução");

        // Validação 2: Veículo deve existir, estar DISPONIVEL e sem conflito de datas com reservas ativas
        Veiculo veiculo = veiculoService.buscarPorCodigo(veiculoCodigo);
        if (veiculo.getStatus() != StatusVeiculo.DISPONIVEL) {
            throw new RegraDeNegocioException("O veículo selecionado não está disponível para locação (status atual: " + veiculo.getStatus() + ").");
        }

        boolean existeConflito = reservaRepository.existsOverlappingReservation(
                veiculo.getCodigo(),
                List.of(StatusReserva.PENDENTE, StatusReserva.RESERVADA, StatusReserva.EM_ANDAMENTO),
                dataRetirada,
                dataDevolucao
        );
        if (existeConflito) {
            throw new RegraDeNegocioException("O veículo já possui reserva conflitante para o período selecionado.");
        }

        // Validação 4: Cálculo do valor total: diárias + 1 diária adicional se passar da tolerância de 3h
        long dias = calcularDiarias(dataRetirada, dataDevolucao, horaRetirada, horaDevolucao);
        BigDecimal valorDiaria = veiculo.getCategoria().getValorDiaria();
        BigDecimal valorTotal = valorDiaria.multiply(BigDecimal.valueOf(dias));

        Reserva reserva = Reserva.builder()
                .dataReserva(dataAtual)
                .dataRetirada(dataRetirada)
                .dataDevolucao(dataDevolucao)
                .horaRetirada(horaRetirada)
                .horaDevolucao(horaDevolucao)
                .agenciaRetirada(agenciaRetirada)
                .agenciaDevolucao(agenciaDevolucao)
                .valorTotal(valorTotal)
                .status(StatusReserva.PENDENTE)
                .cliente(cliente)
                .veiculo(veiculo)
                .build();

        return reservaRepository.save(reserva);
    }

    public long calcularDiarias(LocalDate dataRetirada, LocalDate dataDevolucao, LocalTime horaRetirada, LocalTime horaDevolucao) {
        long dias = ChronoUnit.DAYS.between(dataRetirada, dataDevolucao);
        if (dias <= 0) {
            dias = 1;
        }
        if (horaRetirada != null && horaDevolucao != null
                && horaDevolucao.isAfter(horaRetirada.plusHours(TOLERANCIA_HORAS_DEVOLUCAO))) {
            dias += 1;
        }
        return dias;
    }

    private Agencia resolverAgencia(Long agenciaCodigo, boolean buscarPadraoSeNulo) {
        if (agenciaService == null) {
            return null;
        }
        if (agenciaCodigo != null) {
            Agencia agencia = agenciaService.buscarPorCodigo(agenciaCodigo);
            if (Boolean.FALSE.equals(agencia.getAtiva())) {
                throw new RegraDeNegocioException("A agência selecionada está inativa: " + agencia.getNome());
            }
            return agencia;
        }
        return buscarPadraoSeNulo ? agenciaService.buscarPadraoAtiva().orElse(null) : null;
    }

    private void validarHorarioAgencia(Agencia agencia, LocalTime horario, String operacao) {
        if (agencia == null || horario == null) {
            return;
        }
        if (horario.isBefore(agencia.getHorarioAbertura()) || horario.isAfter(agencia.getHorarioFechamento())) {
            throw new RegraDeNegocioException(
                    String.format(
                            "Horário de %s (%s) fora do expediente da agência %s (%s às %s).",
                            operacao, horario, agencia.getNome(), agencia.getHorarioAbertura(), agencia.getHorarioFechamento()
                    )
            );
        }
    }

    @Transactional
    public Reserva cancelar(Long codigo, String motivoCancelamento) {
        Reserva reserva = buscarPorCodigo(codigo);

        // Validação 6: Cancelamento só é permitido para PENDENTE ou RESERVADA, exigindo motivo
        if (motivoCancelamento == null || motivoCancelamento.trim().isEmpty()) {
            throw new RegraDeNegocioException("A justificativa de cancelamento é obrigatória.");
        }

        if (reserva.getStatus() != StatusReserva.PENDENTE && reserva.getStatus() != StatusReserva.RESERVADA) {
            throw new RegraDeNegocioException("Apenas reservas com status PENDENTE ou RESERVADA podem ser canceladas. Status atual: " + reserva.getStatus());
        }

        reserva.setStatus(StatusReserva.CANCELADA);
        reserva.setMotivoCancelamento(motivoCancelamento.trim());

        // Se o veículo estiver reservado, volta a ficar disponível
        if (reserva.getVeiculo().getStatus() == StatusVeiculo.RESERVADO) {
            reserva.getVeiculo().setStatus(StatusVeiculo.DISPONIVEL);
        }

        return reservaRepository.save(reserva);
    }

    @Transactional
    public Reserva registrarRetirada(Long codigo) {
        return registrarRetirada(codigo, null);
    }

    @Transactional
    public Reserva registrarRetirada(Long codigo, VistoriaRequestDTO vistoriaDto) {
        Reserva reserva = buscarPorCodigo(codigo);
        if (reserva.getStatus() != StatusReserva.RESERVADA) {
            throw new RegraDeNegocioException("A retirada só pode ser realizada para reservas com status RESERVADA. Status atual: " + reserva.getStatus());
        }
        if (vistoriaDto != null) {
            reserva.setVistoriaRetirada(construirVistoria(vistoriaDto));
        } else {
            reserva.setVistoriaRetirada(Vistoria.builder()
                    .dataHoraRegistro(LocalDateTime.now(clock))
                    .build());
        }
        reserva.setStatus(StatusReserva.EM_ANDAMENTO);
        reserva.getVeiculo().setStatus(StatusVeiculo.EM_USO);
        return reservaRepository.save(reserva);
    }

    @Transactional
    public Reserva registrarDevolucao(Long codigo) {
        return registrarDevolucao(codigo, null);
    }

    @Transactional
    public Reserva registrarDevolucao(Long codigo, VistoriaRequestDTO vistoriaDto) {
        Reserva reserva = buscarPorCodigo(codigo);
        if (reserva.getStatus() != StatusReserva.EM_ANDAMENTO) {
            throw new RegraDeNegocioException("A devolução só pode ser realizada para reservas em andamento. Status atual: " + reserva.getStatus());
        }
        if (vistoriaDto != null) {
            Integer kmRetirada = reserva.getVistoriaRetirada() != null ? reserva.getVistoriaRetirada().getQuilometragem() : null;
            if (kmRetirada != null && vistoriaDto.quilometragem() != null && vistoriaDto.quilometragem() < kmRetirada) {
                throw new RegraDeNegocioException(
                        "A quilometragem da devolução (" + vistoriaDto.quilometragem()
                                + " km) não pode ser inferior à registrada na retirada (" + kmRetirada + " km)."
                );
            }
            reserva.setVistoriaDevolucao(construirVistoria(vistoriaDto));
        } else {
            reserva.setVistoriaDevolucao(Vistoria.builder()
                    .dataHoraRegistro(LocalDateTime.now(clock))
                    .build());
        }
        reserva.setStatus(StatusReserva.CONCLUIDA);
        reserva.getVeiculo().setStatus(StatusVeiculo.DISPONIVEL);
        return reservaRepository.save(reserva);
    }

    private Vistoria construirVistoria(VistoriaRequestDTO dto) {
        return Vistoria.builder()
                .quilometragem(dto.quilometragem())
                .nivelCombustivel(dto.nivelCombustivel())
                .observacoes(dto.observacoes() != null && !dto.observacoes().isBlank() ? dto.observacoes().trim() : null)
                .dataHoraRegistro(LocalDateTime.now(clock))
                .build();
    }
}
