package br.edu.uea.locadora.dto;

import br.edu.uea.locadora.model.Categoria;
import java.math.BigDecimal;

public record CategoriaResponseDTO(
        Long codigo,
        String nome,
        BigDecimal valorDiaria
) {
    public static CategoriaResponseDTO fromEntity(Categoria categoria) {
        if (categoria == null) return null;
        return new CategoriaResponseDTO(
                categoria.getCodigo(),
                categoria.getNome(),
                categoria.getValorDiaria()
        );
    }
}
