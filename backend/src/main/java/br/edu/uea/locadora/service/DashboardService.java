package br.edu.uea.locadora.service;

import br.edu.uea.locadora.dto.DashboardMetricasDTO;
import br.edu.uea.locadora.dto.ReservaResponseDTO;
import br.edu.uea.locadora.model.enums.StatusPagamento;
import br.edu.uea.locadora.model.enums.StatusReserva;
import br.edu.uea.locadora.repository.PagamentoRepository;
import br.edu.uea.locadora.repository.ReservaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final PagamentoRepository pagamentoRepository;
    private final ReservaRepository reservaRepository;
    private final Clock clock;

    public DashboardMetricasDTO obterMetricas() {
        BigDecimal faturamentoConfirmado = pagamentoRepository.somarFaturamentoAprovado();
        if (faturamentoConfirmado == null) {
            faturamentoConfirmado = BigDecimal.ZERO;
        }

        BigDecimal receitaPendente = reservaRepository.somarValorTotalPorStatus(StatusReserva.PENDENTE);
        if (receitaPendente == null) {
            receitaPendente = BigDecimal.ZERO;
        }

        long pagamentosAprovados = pagamentoRepository.countByStatus(StatusPagamento.APROVADO);
        BigDecimal ticketMedio = pagamentosAprovados > 0
                ? faturamentoConfirmado.divide(BigDecimal.valueOf(pagamentosAprovados), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        LocalDate hoje = LocalDate.now(clock);
        long devolucoesHoje = reservaRepository.countByStatusAndDataDevolucao(StatusReserva.EM_ANDAMENTO, hoje);
        long devolucoesAtrasadas = reservaRepository.countByStatusAndDataDevolucaoBefore(StatusReserva.EM_ANDAMENTO, hoje);
        List<ReservaResponseDTO> emAlerta = reservaRepository
                .findTop10ByStatusAndDataDevolucaoLessThanEqualOrderByDataDevolucaoAsc(StatusReserva.EM_ANDAMENTO, hoje)
                .stream()
                .map(ReservaResponseDTO::fromEntity)
                .toList();

        return new DashboardMetricasDTO(
                faturamentoConfirmado,
                receitaPendente,
                ticketMedio,
                pagamentosAprovados,
                devolucoesHoje,
                devolucoesAtrasadas,
                emAlerta
        );
    }
}
