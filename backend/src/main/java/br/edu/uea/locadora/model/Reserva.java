package br.edu.uea.locadora.model;

import br.edu.uea.locadora.model.enums.StatusReserva;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

@Entity
@Table(name = "reserva")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long codigo;

    @Column(name = "data_reserva", nullable = false)
    private LocalDate dataReserva;

    @Column(name = "data_retirada", nullable = false)
    private LocalDate dataRetirada;

    @Column(name = "data_devolucao", nullable = false)
    private LocalDate dataDevolucao;

    @Column(name = "valor_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorTotal;

    @Column(name = "motivo_cancelamento", length = 500)
    private String motivoCancelamento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusReserva status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_codigo", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "veiculo_codigo", nullable = false)
    private Veiculo veiculo;

    @Builder.Default
    @Column(name = "hora_retirada")
    private LocalTime horaRetirada = LocalTime.of(9, 0);

    @Builder.Default
    @Column(name = "hora_devolucao")
    private LocalTime horaDevolucao = LocalTime.of(9, 0);

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agencia_retirada_codigo")
    private Agencia agenciaRetirada;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agencia_devolucao_codigo")
    private Agencia agenciaDevolucao;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "quilometragem", column = @Column(name = "retirada_km")),
            @AttributeOverride(name = "nivelCombustivel", column = @Column(name = "retirada_nivel_combustivel", length = 20)),
            @AttributeOverride(name = "observacoes", column = @Column(name = "retirada_observacoes", length = 500)),
            @AttributeOverride(name = "dataHoraRegistro", column = @Column(name = "retirada_data_hora"))
    })
    private Vistoria vistoriaRetirada;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "quilometragem", column = @Column(name = "devolucao_km")),
            @AttributeOverride(name = "nivelCombustivel", column = @Column(name = "devolucao_nivel_combustivel", length = 20)),
            @AttributeOverride(name = "observacoes", column = @Column(name = "devolucao_observacoes", length = 500)),
            @AttributeOverride(name = "dataHoraRegistro", column = @Column(name = "devolucao_data_hora"))
    })
    private Vistoria vistoriaDevolucao;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Reserva reserva = (Reserva) o;
        return codigo != null && Objects.equals(codigo, reserva.codigo);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
