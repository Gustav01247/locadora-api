package br.edu.uea.locadora.model;

import br.edu.uea.locadora.model.enums.StatusVeiculo;
import br.edu.uea.locadora.model.enums.TipoCambio;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Objects;

@Entity
@Table(name = "veiculo")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class Veiculo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long codigo;

    @Column(nullable = false, unique = true, length = 10)
    private String placa;

    @Column(nullable = false, length = 100)
    private String modelo;

    @Column(nullable = false, length = 100)
    private String marca;

    @Column(nullable = false)
    private Integer ano;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusVeiculo status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_codigo", nullable = false)
    private Categoria categoria;

    @Column(name = "imagem_url", length = 300)
    private String imagemUrl;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private TipoCambio cambio = TipoCambio.AUTOMATICO;

    @Builder.Default
    private Integer lugares = 5;

    @Builder.Default
    private Integer portas = 4;

    @Builder.Default
    @Column(name = "capacidade_malas")
    private Integer capacidadeMalas = 2;

    @Builder.Default
    @Column(length = 40)
    private String combustivel = "Flex";

    @Builder.Default
    @Column(name = "ar_condicionado")
    private Boolean arCondicionado = true;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Veiculo veiculo = (Veiculo) o;
        return codigo != null && Objects.equals(codigo, veiculo.codigo);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
