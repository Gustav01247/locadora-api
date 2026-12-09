package br.edu.uea.locadora.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ClienteRequestDTO(
        @NotBlank(message = "O nome é obrigatório")
        String nome,

        @NotBlank(message = "A CNH é obrigatória")
        String cnh,

        @NotBlank(message = "O telefone é obrigatório")
        String telefone,

        Boolean ativo,

        @NotNull(message = "O endereço é obrigatório")
        @Valid
        EnderecoDTO endereco
) {
}
