package br.edu.uea.locadora.dto;

import br.edu.uea.locadora.model.Cliente;

public record ClienteResponseDTO(
        Long codigo,
        String nome,
        String cnh,
        String telefone,
        Boolean ativo,
        EnderecoDTO endereco
) {
    public static ClienteResponseDTO fromEntity(Cliente cliente) {
        if (cliente == null) return null;
        return new ClienteResponseDTO(
                cliente.getCodigo(),
                cliente.getNome(),
                cliente.getCnh(),
                cliente.getTelefone(),
                cliente.getAtivo(),
                EnderecoDTO.fromEntity(cliente.getEndereco())
        );
    }
}
