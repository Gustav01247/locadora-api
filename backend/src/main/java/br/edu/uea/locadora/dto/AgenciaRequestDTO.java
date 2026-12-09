package br.edu.uea.locadora.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;

public record AgenciaRequestDTO(
        @NotBlank(message = "O nome da agência é obrigatório")
        @Size(max = 120)
        String nome,

        @NotBlank(message = "A cidade é obrigatória")
        @Size(max = 100)
        String cidade,

        @NotBlank(message = "A UF é obrigatória")
        @Size(min = 2, max = 2, message = "A UF deve possuir 2 letras")
        String estado,

        @NotBlank(message = "O endereço é obrigatório")
        @Size(max = 200)
        String endereco,

        @NotBlank(message = "O telefone é obrigatório")
        @Size(max = 25)
        String telefone,

        @NotNull(message = "O horário de abertura é obrigatório")
        LocalTime horarioAbertura,

        @NotNull(message = "O horário de fechamento é obrigatório")
        LocalTime horarioFechamento,

        Boolean ativa
) {
}
