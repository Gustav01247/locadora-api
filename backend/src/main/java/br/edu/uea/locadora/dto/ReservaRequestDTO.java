package br.edu.uea.locadora.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;

public record ReservaRequestDTO(
        Long clienteCodigo,

        @NotNull(message = "O código do veículo é obrigatório")
        Long veiculoCodigo,

        @NotNull(message = "A data de retirada é obrigatória")
        LocalDate dataRetirada,

        @NotNull(message = "A data de devolução é obrigatória")
        LocalDate dataDevolucao,

        LocalTime horaRetirada,

        LocalTime horaDevolucao,

        Long agenciaRetiradaCodigo,

        Long agenciaDevolucaoCodigo
) {
    /** Construtor retrocompatível para chamadas existentes sem horário e agência explícitos. */
    public ReservaRequestDTO(
            Long clienteCodigo,
            Long veiculoCodigo,
            LocalDate dataRetirada,
            LocalDate dataDevolucao
    ) {
        this(clienteCodigo, veiculoCodigo, dataRetirada, dataDevolucao, null, null, null, null);
    }
}
