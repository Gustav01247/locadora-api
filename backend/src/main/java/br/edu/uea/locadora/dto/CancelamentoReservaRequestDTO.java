package br.edu.uea.locadora.dto;

import jakarta.validation.constraints.NotBlank;

public record CancelamentoReservaRequestDTO(
        @NotBlank(message = "O motivo do cancelamento é obrigatório")
        String motivo
) {
}
