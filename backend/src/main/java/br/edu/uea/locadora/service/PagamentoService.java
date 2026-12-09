package br.edu.uea.locadora.service;

import br.edu.uea.locadora.model.Pagamento;
import br.edu.uea.locadora.model.Reserva;
import br.edu.uea.locadora.model.enums.FormaPagamento;
import br.edu.uea.locadora.model.enums.StatusPagamento;
import br.edu.uea.locadora.model.enums.StatusReserva;
import br.edu.uea.locadora.model.enums.StatusVeiculo;
import br.edu.uea.locadora.repository.PagamentoRepository;
import br.edu.uea.locadora.repository.ReservaRepository;
import br.edu.uea.locadora.service.exception.RecursoNaoEncontradoException;
import br.edu.uea.locadora.service.exception.RegraDeNegocioException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PagamentoService {

    private final PagamentoRepository pagamentoRepository;
    private final ReservaService reservaService;
    private final ReservaRepository reservaRepository;
    private final Clock clock;

    public Pagamento buscarPorCodigo(Long codigo) {
        return pagamentoRepository.findById(codigo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pagamento não encontrado com o código: " + codigo));
    }

    public List<Pagamento> listarPorReserva(Long reservaCodigo) {
        return pagamentoRepository.findByReservaCodigo(reservaCodigo);
    }

    public org.springframework.data.domain.Page<Pagamento> listarTodos(org.springframework.data.domain.Pageable pageable) {
        return pagamentoRepository.findAll(pageable);
    }

    public org.springframework.data.domain.Page<Pagamento> listarPorCliente(Long clienteCodigo, org.springframework.data.domain.Pageable pageable) {
        return pagamentoRepository.findByReservaClienteCodigo(clienteCodigo, pageable);
    }

    @Transactional
    public Pagamento registrarPagamento(Long reservaCodigo, BigDecimal valor, FormaPagamento formaPagamento,
                                       StatusPagamento status, String codigoTransacao) {
        // Validação de valor positivo
        if (valor == null || valor.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RegraDeNegocioException("O valor do pagamento deve ser estritamente positivo.");
        }

        if (formaPagamento == null) {
            throw new RegraDeNegocioException("A forma de pagamento deve ser informada.");
        }

        if (status == null) {
            status = StatusPagamento.PENDENTE;
        }

        if (codigoTransacao == null || codigoTransacao.trim().isEmpty()) {
            throw new RegraDeNegocioException("O código da transação é obrigatório.");
        }

        Reserva reserva = reservaService.buscarPorCodigo(reservaCodigo);

        if (reserva.getStatus() != StatusReserva.PENDENTE) {
            throw new RegraDeNegocioException("Pagamento só pode ser registrado para reservas com status PENDENTE. Status atual: " + reserva.getStatus());
        }

        LocalDate dataPagamento = LocalDate.now(clock);

        // Validação 5: Pagamento APROVADO altera status da Reserva para RESERVADA e do Veículo para RESERVADO
        if (status == StatusPagamento.APROVADO) {
            reserva.setStatus(StatusReserva.RESERVADA);
            reserva.getVeiculo().setStatus(StatusVeiculo.RESERVADO);
            reservaRepository.save(reserva);
        }

        Pagamento pagamento = Pagamento.builder()
                .dataPagamento(dataPagamento)
                .valor(valor)
                .formaPagamento(formaPagamento)
                .status(status)
                .codigoTransacao(codigoTransacao.trim())
                .reserva(reserva)
                .build();

        return pagamentoRepository.save(pagamento);
    }
}
