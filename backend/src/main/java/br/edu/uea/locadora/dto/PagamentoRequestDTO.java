package br.edu.uea.locadora.dto;

import br.edu.uea.locadora.model.enums.FormaPagamento;
import br.edu.uea.locadora.model.enums.StatusPagamento;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record PagamentoRequestDTO(
        Long reservaCodigo,

        @NotNull(message = "O valor é obrigatório")
        @DecimalMin(value = "0.01", message = "O valor deve ser estritamente positivo")
        BigDecimal valor,

        @NotNull(message = "A forma de pagamento é obrigatória")
        FormaPagamento formaPagamento,

        StatusPagamento status,

        @NotBlank(message = "O código da transação é obrigatório")
        String codigoTransacao
) {
}
