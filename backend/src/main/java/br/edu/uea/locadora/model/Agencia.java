package br.edu.uea.locadora.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalTime;
import java.util.Objects;

@Entity
@Table(name = "agencia")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class Agencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long codigo;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, length = 100)
    private String cidade;

    @Column(nullable = false, length = 2)
    private String estado;

    @Column(nullable = false, length = 200)
    private String endereco;

    @Column(nullable = false, length = 25)
    private String telefone;

    @Builder.Default
    @Column(name = "horario_abertura", nullable = false)
    private LocalTime horarioAbertura = LocalTime.of(7, 0);

    @Builder.Default
    @Column(name = "horario_fechamento", nullable = false)
    private LocalTime horarioFechamento = LocalTime.of(22, 0);

    @Builder.Default
    @Column(nullable = false)
    private Boolean ativa = true;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Agencia agencia = (Agencia) o;
        return codigo != null && Objects.equals(codigo, agencia.codigo);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
