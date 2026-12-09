package br.edu.uea.locadora.dto;

import br.edu.uea.locadora.model.Veiculo;
import br.edu.uea.locadora.model.enums.StatusVeiculo;
import br.edu.uea.locadora.model.enums.TipoCambio;

public record VeiculoResponseDTO(
        Long codigo,
        String placa,
        String modelo,
        String marca,
        Integer ano,
        StatusVeiculo status,
        CategoriaResponseDTO categoria,
        String imagemUrl,
        TipoCambio cambio,
        Integer lugares,
        Integer portas,
        Integer capacidadeMalas,
        String combustivel,
        Boolean arCondicionado
) {
    public static VeiculoResponseDTO fromEntity(Veiculo veiculo) {
        if (veiculo == null) return null;
        return new VeiculoResponseDTO(
                veiculo.getCodigo(),
                veiculo.getPlaca(),
                veiculo.getModelo(),
                veiculo.getMarca(),
                veiculo.getAno(),
                veiculo.getStatus(),
                CategoriaResponseDTO.fromEntity(veiculo.getCategoria()),
                veiculo.getImagemUrl(),
                veiculo.getCambio(),
                veiculo.getLugares(),
                veiculo.getPortas(),
                veiculo.getCapacidadeMalas(),
                veiculo.getCombustivel(),
                veiculo.getArCondicionado()
        );
    }
}
