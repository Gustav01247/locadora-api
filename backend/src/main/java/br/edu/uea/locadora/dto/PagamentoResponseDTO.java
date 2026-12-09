package br.edu.uea.locadora.dto;

import br.edu.uea.locadora.model.Pagamento;
import br.edu.uea.locadora.model.enums.FormaPagamento;
import br.edu.uea.locadora.model.enums.StatusPagamento;
import java.math.BigDecimal;
import java.time.LocalDate;

public record PagamentoResponseDTO(
        Long codigo,
        LocalDate dataPagamento,
        BigDecimal valor,
        FormaPagamento formaPagamento,
        StatusPagamento status,
        String codigoTransacao,
        Long reservaCodigo
) {
    public static PagamentoResponseDTO fromEntity(Pagamento pagamento) {
        if (pagamento == null) return null;
        Long reservaCodigo = pagamento.getReserva() != null ? pagamento.getReserva().getCodigo() : null;
        return new PagamentoResponseDTO(
                pagamento.getCodigo(),
                pagamento.getDataPagamento(),
                pagamento.getValor(),
                pagamento.getFormaPagamento(),
                pagamento.getStatus(),
                pagamento.getCodigoTransacao(),
                reservaCodigo
        );
    }
}
