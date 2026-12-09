package br.edu.uea.locadora.controller;

import br.edu.uea.locadora.dto.CancelamentoReservaRequestDTO;
import br.edu.uea.locadora.dto.PageResponse;
import br.edu.uea.locadora.dto.PagamentoRequestDTO;
import br.edu.uea.locadora.dto.PagamentoResponseDTO;
import br.edu.uea.locadora.dto.ReservaRequestDTO;
import br.edu.uea.locadora.dto.ReservaResponseDTO;
import br.edu.uea.locadora.dto.VistoriaRequestDTO;
import br.edu.uea.locadora.model.Pagamento;
import br.edu.uea.locadora.model.Reserva;
import br.edu.uea.locadora.model.enums.StatusReserva;
import br.edu.uea.locadora.repository.spec.ReservaSpecification;
import br.edu.uea.locadora.service.ClienteAutenticadoService;
import br.edu.uea.locadora.service.PagamentoService;
import br.edu.uea.locadora.service.ReservaService;
import br.edu.uea.locadora.util.PaginationUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;

@Tag(name = "Reservas", description = "Ciclo de vida de reservas de veículos, validação cronológica e cancelamentos")
@RestController
@RequestMapping("/api/reservas")
@RequiredArgsConstructor
public class ReservaController {

    private final ReservaService reservaService;
    private final PagamentoService pagamentoService;
    private final ClienteAutenticadoService clienteAutenticadoService;

    @Operation(summary = "Criar reserva de veículo", description = "Vincula cliente ativo a veículo disponível em período válido. Reserva inicia com status PENDENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Reserva criada com status PENDENTE"),
            @ApiResponse(responseCode = "400", description = "Datas inválidas ou parâmetros inconsistentes"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Cliente sem permissão para criar reserva em nome de terceiros"),
            @ApiResponse(responseCode = "404", description = "Cliente ou veículo não encontrado"),
            @ApiResponse(responseCode = "409", description = "Cliente inativo ou conflito de datas de sobreposição do veículo")
    })
    @PostMapping
    public ResponseEntity<ReservaResponseDTO> criar(@RequestBody @Valid ReservaRequestDTO dto) {
        Long clienteCodigoEfetivo = clienteAutenticadoService.resolverClienteParaCriacaoReserva(dto.clienteCodigo());
        Reserva salva = reservaService.criarReserva(
                clienteCodigoEfetivo,
                dto.veiculoCodigo(),
                dto.dataRetirada(),
                dto.dataDevolucao(),
                dto.horaRetirada(),
                dto.horaDevolucao(),
                dto.agenciaRetiradaCodigo(),
                dto.agenciaDevolucaoCodigo()
        );

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{codigo}")
                .buildAndExpand(salva.getCodigo())
                .toUri();

        return ResponseEntity.created(location).body(ReservaResponseDTO.fromEntity(salva));
    }

    @Operation(summary = "Listar reservas com filtros combinados", description = "Consulta paginada de reservas combinando período, cliente, veículo e status por AND. Para ROLE_CLIENTE, restringe automaticamente às próprias reservas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listagem de reservas retornada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    @GetMapping
    public ResponseEntity<PageResponse<ReservaResponseDTO>> listar(
            @Parameter(description = "Data de retirada a partir de (AAAA-MM-DD)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @Parameter(description = "Data de retirada até (AAAA-MM-DD)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @Parameter(description = "Filtrar por código do cliente") @RequestParam(required = false) Long clienteCodigo,
            @Parameter(description = "Filtrar por código do veículo") @RequestParam(required = false) Long veiculoCodigo,
            @Parameter(description = "Filtrar por status da reserva (PENDENTE, RESERVADA, EM_ANDAMENTO, CONCLUIDA, CANCELADA)") @RequestParam(required = false) StatusReserva status,
            @Parameter(description = "Número da página (iniciando em 0)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Quantidade de registros por página (máx. 100)") @RequestParam(defaultValue = "20") int size
    ) {
        Long clienteFiltroEfetivo = clienteAutenticadoService.isApenasCliente()
                ? clienteAutenticadoService.obterClienteCodigoAutenticado()
                : clienteCodigo;

        Specification<Reserva> spec = ReservaSpecification.comFiltros(
                dataInicio, dataFim, clienteFiltroEfetivo, veiculoCodigo, status
        );
        Pageable pageable = PaginationUtils.criarPageable(page, size, Sort.unsorted());

        PageResponse<ReservaResponseDTO> response = PageResponse.from(
                reservaService.listar(spec, pageable),
                ReservaResponseDTO::fromEntity
        );
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Buscar reserva por código", description = "Retorna os detalhes completos da reserva informada.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reserva encontrada"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado a reserva de outro cliente"),
            @ApiResponse(responseCode = "404", description = "Reserva não encontrada")
    })
    @GetMapping("/{codigo}")
    public ResponseEntity<ReservaResponseDTO> buscarPorCodigo(@PathVariable Long codigo) {
        Reserva reserva = reservaService.buscarPorCodigo(codigo);
        clienteAutenticadoService.validarAcessoReserva(reserva);
        return ResponseEntity.ok(ReservaResponseDTO.fromEntity(reserva));
    }

    @Operation(summary = "Confirmar retirada de veículo", description = "Transiciona a reserva de RESERVADA para EM_ANDAMENTO e o veículo para EM_USO. Requer ROLE_ADMIN ou ROLE_ATENDENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Retirada registrada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado (requer ROLE_ADMIN ou ROLE_ATENDENTE)"),
            @ApiResponse(responseCode = "404", description = "Reserva não encontrada"),
            @ApiResponse(responseCode = "409", description = "Reserva não está com status RESERVADA")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'ATENDENTE')")
    @PostMapping("/{codigo}/retirada")
    public ResponseEntity<ReservaResponseDTO> registrarRetirada(
            @PathVariable Long codigo,
            @RequestBody(required = false) @Valid VistoriaRequestDTO dto
    ) {
        Reserva atualizada = reservaService.registrarRetirada(codigo, dto);
        return ResponseEntity.ok(ReservaResponseDTO.fromEntity(atualizada));
    }

    @Operation(summary = "Registrar devolução de veículo", description = "Transiciona a reserva de EM_ANDAMENTO para CONCLUIDA, registra vistoria opcional e libera o veículo para DISPONIVEL. Requer ROLE_ADMIN ou ROLE_ATENDENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Devolução registrada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado (requer ROLE_ADMIN ou ROLE_ATENDENTE)"),
            @ApiResponse(responseCode = "404", description = "Reserva não encontrada"),
            @ApiResponse(responseCode = "409", description = "Reserva não está com status EM_ANDAMENTO ou quilometragem inconsistente")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'ATENDENTE')")
    @PostMapping("/{codigo}/devolucao")
    public ResponseEntity<ReservaResponseDTO> registrarDevolucao(
            @PathVariable Long codigo,
            @RequestBody(required = false) @Valid VistoriaRequestDTO dto
    ) {
        Reserva atualizada = reservaService.registrarDevolucao(codigo, dto);
        return ResponseEntity.ok(ReservaResponseDTO.fromEntity(atualizada));
    }

    @Operation(summary = "Cancelar reserva", description = "Permite o cancelamento de reservas com status PENDENTE ou RESERVADA, exigindo justificativa obrigatória.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reserva cancelada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Motivo de cancelamento não informado"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado a reserva de outro cliente"),
            @ApiResponse(responseCode = "404", description = "Reserva não encontrada"),
            @ApiResponse(responseCode = "409", description = "Cancelamento não permitido para status atual da reserva")
    })
    @PutMapping("/{codigo}/cancelar")
    public ResponseEntity<ReservaResponseDTO> cancelar(
            @PathVariable Long codigo,
            @RequestBody @Valid CancelamentoReservaRequestDTO dto
    ) {
        Reserva existente = reservaService.buscarPorCodigo(codigo);
        clienteAutenticadoService.validarAcessoReserva(existente);
        Reserva cancelada = reservaService.cancelar(codigo, dto.motivo());
        return ResponseEntity.ok(ReservaResponseDTO.fromEntity(cancelada));
    }

    @Operation(summary = "Registrar tentativa de pagamento da reserva", description = "Registra um pagamento para a reserva. Se APROVADO, altera o status da reserva para RESERVADA e do veículo para RESERVADO.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Pagamento registrado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados do pagamento inválidos"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado a reserva de outro cliente"),
            @ApiResponse(responseCode = "404", description = "Reserva não encontrada"),
            @ApiResponse(responseCode = "409", description = "Pagamento rejeitado ou reserva não está em status PENDENTE")
    })
    @PostMapping("/{codigo}/pagamentos")
    public ResponseEntity<PagamentoResponseDTO> registrarPagamento(
            @PathVariable Long codigo,
            @RequestBody @Valid PagamentoRequestDTO dto
    ) {
        Reserva existente = reservaService.buscarPorCodigo(codigo);
        clienteAutenticadoService.validarAcessoReserva(existente);
        Pagamento pagamento = pagamentoService.registrarPagamento(
                codigo,
                dto.valor(),
                dto.formaPagamento(),
                dto.status(),
                dto.codigoTransacao()
        );

        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/pagamentos/{codigo}")
                .buildAndExpand(pagamento.getCodigo())
                .toUri();

        return ResponseEntity.created(location).body(PagamentoResponseDTO.fromEntity(pagamento));
    }
}
