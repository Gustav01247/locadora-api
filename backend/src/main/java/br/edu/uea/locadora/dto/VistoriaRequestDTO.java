package br.edu.uea.locadora.dto;

import br.edu.uea.locadora.model.enums.NivelCombustivel;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record VistoriaRequestDTO(
        @Min(value = 0, message = "A quilometragem não pode ser negativa")
        Integer quilometragem,

        NivelCombustivel nivelCombustivel,

        @Size(max = 500, message = "As observações da vistoria devem ter no máximo 500 caracteres")
        String observacoes
) {
}
