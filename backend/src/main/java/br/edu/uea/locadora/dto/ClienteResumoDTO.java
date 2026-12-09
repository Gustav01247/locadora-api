package br.edu.uea.locadora.dto;

import br.edu.uea.locadora.model.Cliente;

public record ClienteResumoDTO(
        Long codigo,
        String nome,
        String cnh
) {
    public static ClienteResumoDTO fromEntity(Cliente cliente) {
        if (cliente == null) return null;
        return new ClienteResumoDTO(
                cliente.getCodigo(),
                cliente.getNome(),
                cliente.getCnh()
        );
    }
}
