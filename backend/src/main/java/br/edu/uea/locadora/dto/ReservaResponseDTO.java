package br.edu.uea.locadora.dto;

import br.edu.uea.locadora.model.Reserva;
import br.edu.uea.locadora.model.enums.StatusReserva;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public record ReservaResponseDTO(
        Long codigo,
        LocalDate dataReserva,
        LocalDate dataRetirada,
        LocalDate dataDevolucao,
        BigDecimal valorTotal,
        String motivoCancelamento,
        StatusReserva status,
        ClienteResumoDTO cliente,
        VeiculoResumoDTO veiculo,
        LocalTime horaRetirada,
        LocalTime horaDevolucao,
        AgenciaResponseDTO agenciaRetirada,
        AgenciaResponseDTO agenciaDevolucao,
        VistoriaResponseDTO vistoriaRetirada,
        VistoriaResponseDTO vistoriaDevolucao
) {
    public static ReservaResponseDTO fromEntity(Reserva reserva) {
        if (reserva == null) return null;
        return new ReservaResponseDTO(
                reserva.getCodigo(),
                reserva.getDataReserva(),
                reserva.getDataRetirada(),
                reserva.getDataDevolucao(),
                reserva.getValorTotal(),
                reserva.getMotivoCancelamento(),
                reserva.getStatus(),
                ClienteResumoDTO.fromEntity(reserva.getCliente()),
                VeiculoResumoDTO.fromEntity(reserva.getVeiculo()),
                reserva.getHoraRetirada(),
                reserva.getHoraDevolucao(),
                AgenciaResponseDTO.fromEntity(reserva.getAgenciaRetirada()),
                AgenciaResponseDTO.fromEntity(reserva.getAgenciaDevolucao()),
                VistoriaResponseDTO.fromEntity(reserva.getVistoriaRetirada()),
                VistoriaResponseDTO.fromEntity(reserva.getVistoriaDevolucao())
        );
    }
}
