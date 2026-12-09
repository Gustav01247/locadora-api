package br.edu.uea.locadora.dto;

import br.edu.uea.locadora.model.enums.StatusVeiculo;
import br.edu.uea.locadora.model.enums.TipoCambio;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record VeiculoRequestDTO(
        @NotBlank(message = "A placa é obrigatória")
        String placa,

        @NotBlank(message = "O modelo é obrigatório")
        String modelo,

        @NotBlank(message = "A marca é obrigatória")
        String marca,

        @NotNull(message = "O ano é obrigatório")
        @Min(value = 1900, message = "O ano deve ser válido")
        Integer ano,

        StatusVeiculo status,

        @NotNull(message = "O código da categoria é obrigatório")
        Long categoriaCodigo,

        @Size(max = 300, message = "A URL da imagem deve ter no máximo 300 caracteres")
        String imagemUrl,

        TipoCambio cambio,

        @Min(value = 2, message = "Lugares deve ser no mínimo 2")
        @Max(value = 15, message = "Lugares deve ser no máximo 15")
        Integer lugares,

        @Min(value = 2, message = "Portas deve ser no mínimo 2")
        @Max(value = 5, message = "Portas deve ser no máximo 5")
        Integer portas,

        @Min(value = 0, message = "Capacidade de malas não pode ser negativa")
        @Max(value = 10, message = "Capacidade de malas deve ser no máximo 10")
        Integer capacidadeMalas,

        @Size(max = 40, message = "O tipo de combustível deve ter no máximo 40 caracteres")
        String combustivel,

        Boolean arCondicionado
) {
    /** Construtor retrocompatível para chamadas existentes sem ficha técnica explícita. */
    public VeiculoRequestDTO(
            String placa,
            String modelo,
            String marca,
            Integer ano,
            StatusVeiculo status,
            Long categoriaCodigo
    ) {
        this(placa, modelo, marca, ano, status, categoriaCodigo, null, null, null, null, null, null, null);
    }
}
