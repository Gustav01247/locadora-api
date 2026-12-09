package br.edu.uea.locadora.model;

import br.edu.uea.locadora.model.enums.NivelCombustivel;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Vistoria {

    @Column(name = "km")
    private Integer quilometragem;

    @Enumerated(EnumType.STRING)
    @Column(name = "nivel_combustivel", length = 20)
    private NivelCombustivel nivelCombustivel;

    @Column(name = "observacoes", length = 500)
    private String observacoes;

    @Column(name = "data_hora_registro")
    private LocalDateTime dataHoraRegistro;
}
