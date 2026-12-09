package br.edu.uea.locadora.dto;

import jakarta.validation.constraints.NotNull;

public record ClienteAtivoRequestDTO(
        @NotNull(message = "O campo ativo é obrigatório")
        Boolean ativo
) {
}
