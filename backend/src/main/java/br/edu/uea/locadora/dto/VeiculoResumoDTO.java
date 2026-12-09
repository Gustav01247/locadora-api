package br.edu.uea.locadora.dto;

import br.edu.uea.locadora.model.Veiculo;
import java.math.BigDecimal;

public record VeiculoResumoDTO(
        Long codigo,
        String placa,
        String modelo,
        String marca,
        String categoriaNome,
        BigDecimal valorDiaria,
        String imagemUrl
) {
    public static VeiculoResumoDTO fromEntity(Veiculo veiculo) {
        if (veiculo == null) return null;
        String categoriaNome = veiculo.getCategoria() != null ? veiculo.getCategoria().getNome() : null;
        BigDecimal valorDiaria = veiculo.getCategoria() != null ? veiculo.getCategoria().getValorDiaria() : null;
        return new VeiculoResumoDTO(
                veiculo.getCodigo(),
                veiculo.getPlaca(),
                veiculo.getModelo(),
                veiculo.getMarca(),
                categoriaNome,
                valorDiaria,
                veiculo.getImagemUrl()
        );
    }
}
