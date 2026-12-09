package br.edu.uea.locadora.dto;

import br.edu.uea.locadora.model.Agencia;

import java.time.LocalTime;

public record AgenciaResponseDTO(
        Long codigo,
        String nome,
        String cidade,
        String estado,
        String endereco,
        String telefone,
        LocalTime horarioAbertura,
        LocalTime horarioFechamento,
        Boolean ativa
) {
    public static AgenciaResponseDTO fromEntity(Agencia agencia) {
        if (agencia == null) return null;
        return new AgenciaResponseDTO(
                agencia.getCodigo(),
                agencia.getNome(),
                agencia.getCidade(),
                agencia.getEstado(),
                agencia.getEndereco(),
                agencia.getTelefone(),
                agencia.getHorarioAbertura(),
                agencia.getHorarioFechamento(),
                agencia.getAtiva()
        );
    }
}
