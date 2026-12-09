package br.edu.uea.locadora.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record CategoriaRequestDTO(
        @NotBlank(message = "O nome da categoria é obrigatório")
        String nome,

        @NotNull(message = "O valor da diária é obrigatório")
        @DecimalMin(value = "0.01", message = "O valor da diária deve ser no mínimo R$ 0,01")
        BigDecimal valorDiaria
) {
}
