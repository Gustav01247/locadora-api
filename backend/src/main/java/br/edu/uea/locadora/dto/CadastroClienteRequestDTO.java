package br.edu.uea.locadora.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CadastroClienteRequestDTO(
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 150, message = "O nome não pode exceder 150 caracteres")
        String nome,

        @NotBlank(message = "O e-mail é obrigatório")
        @Email(message = "O e-mail informado é inválido")
        @Size(max = 150, message = "O e-mail não pode exceder 150 caracteres")
        String email,

        @NotBlank(message = "A senha é obrigatória")
        @Size(min = 6, message = "A senha deve ter no mínimo 6 caracteres")
        String senha,

        @NotBlank(message = "A CNH é obrigatória")
        @Size(max = 20, message = "A CNH não pode exceder 20 caracteres")
        String cnh,

        @NotBlank(message = "O telefone é obrigatório")
        @Size(max = 20, message = "O telefone não pode exceder 20 caracteres")
        String telefone,

        @NotNull(message = "O endereço é obrigatório")
        @Valid
        EnderecoDTO endereco
) {}
