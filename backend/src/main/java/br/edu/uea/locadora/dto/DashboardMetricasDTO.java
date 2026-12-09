package br.edu.uea.locadora.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardMetricasDTO(
        BigDecimal faturamentoConfirmado,
        BigDecimal receitaPendente,
        BigDecimal ticketMedio,
        long pagamentosAprovados,
        long devolucoesHoje,
        long devolucoesAtrasadas,
        List<ReservaResponseDTO> devolucoesEmAlerta
) {
}
