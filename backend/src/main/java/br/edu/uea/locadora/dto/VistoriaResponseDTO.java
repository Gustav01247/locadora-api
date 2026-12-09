package br.edu.uea.locadora.dto;

import br.edu.uea.locadora.model.Vistoria;
import br.edu.uea.locadora.model.enums.NivelCombustivel;

import java.time.LocalDateTime;

public record VistoriaResponseDTO(
        Integer quilometragem,
        NivelCombustivel nivelCombustivel,
        String observacoes,
        LocalDateTime dataHoraRegistro
) {
    public static VistoriaResponseDTO fromEntity(Vistoria vistoria) {
        if (vistoria == null) return null;
        return new VistoriaResponseDTO(
                vistoria.getQuilometragem(),
                vistoria.getNivelCombustivel(),
                vistoria.getObservacoes(),
                vistoria.getDataHoraRegistro()
        );
    }
}
