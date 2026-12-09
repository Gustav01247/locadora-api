package br.edu.uea.locadora.controller;

import br.edu.uea.locadora.dto.PageResponse;
import br.edu.uea.locadora.dto.PagamentoRequestDTO;
import br.edu.uea.locadora.dto.PagamentoResponseDTO;
import br.edu.uea.locadora.model.Pagamento;
import br.edu.uea.locadora.model.Reserva;
import br.edu.uea.locadora.service.ClienteAutenticadoService;
import br.edu.uea.locadora.service.PagamentoService;
import br.edu.uea.locadora.service.ReservaService;
import br.edu.uea.locadora.service.exception.RegraDeNegocioException;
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
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@Tag(name = "Pagamentos", description = "Registro e consulta de pagamentos vinculados a reservas")
@RestController
@RequestMapping("/api/pagamentos")
@RequiredArgsConstructor
public class PagamentoController {

    private final PagamentoService pagamentoService;
    private final ReservaService reservaService;
    private final ClienteAutenticadoService clienteAutenticadoService;

    @Operation(summary = "Registrar pagamento", description = "Efetua a transação financeira de uma reserva. Pagamento APROVADO confirma a reserva.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Pagamento registrado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados do pagamento inválidos ou ausência de reserva"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado a reserva de outro cliente"),
            @ApiResponse(responseCode = "404", description = "Reserva informada não encontrada"),
            @ApiResponse(responseCode = "409", description = "Reserva não está em status PENDENTE ou valor inconsistente")
    })
    @PostMapping
    public ResponseEntity<PagamentoResponseDTO> criar(@RequestBody @Valid PagamentoRequestDTO dto) {
        if (dto.reservaCodigo() == null) {
            throw new RegraDeNegocioException("O código da reserva deve ser informado para registrar o pagamento.");
        }

        Reserva reserva = reservaService.buscarPorCodigo(dto.reservaCodigo());
        clienteAutenticadoService.validarAcessoReserva(reserva);

        Pagamento salvo = pagamentoService.registrarPagamento(
                dto.reservaCodigo(),
                dto.valor(),
                dto.formaPagamento(),
                dto.status(),
                dto.codigoTransacao()
        );

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{codigo}")
                .buildAndExpand(salvo.getCodigo())
                .toUri();

        return ResponseEntity.created(location).body(PagamentoResponseDTO.fromEntity(salvo));
    }

    @Operation(summary = "Listar pagamentos", description = "Consulta paginada de pagamentos do sistema (para ROLE_CLIENTE, apenas das próprias reservas).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listagem de pagamentos retornada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    @GetMapping
    public ResponseEntity<PageResponse<PagamentoResponseDTO>> listar(
            @Parameter(description = "Número da página (iniciando em 0)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Quantidade de registros por página (máx. 100)") @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PaginationUtils.criarPageable(page, size, Sort.unsorted());
        var pageData = clienteAutenticadoService.isApenasCliente()
                ? pagamentoService.listarPorCliente(clienteAutenticadoService.obterClienteCodigoAutenticado(), pageable)
                : pagamentoService.listarTodos(pageable);

        PageResponse<PagamentoResponseDTO> response = PageResponse.from(
                pageData,
                PagamentoResponseDTO::fromEntity
        );
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Buscar pagamento por código", description = "Retorna os detalhes de um pagamento específico pelo código.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pagamento encontrado"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado a pagamento de outro cliente"),
            @ApiResponse(responseCode = "404", description = "Pagamento não encontrado")
    })
    @GetMapping("/{codigo}")
    public ResponseEntity<PagamentoResponseDTO> buscarPorCodigo(@PathVariable Long codigo) {
        Pagamento pagamento = pagamentoService.buscarPorCodigo(codigo);
        clienteAutenticadoService.validarAcessoReserva(pagamento.getReserva());
        return ResponseEntity.ok(PagamentoResponseDTO.fromEntity(pagamento));
    }

    @Operation(summary = "Listar pagamentos de uma reserva", description = "Retorna o histórico de transações financeiras de uma reserva.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Histórico de pagamentos retornado"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado a reserva de outro cliente"),
            @ApiResponse(responseCode = "404", description = "Reserva não encontrada")
    })
    @GetMapping("/reserva/{reservaCodigo}")
    public ResponseEntity<List<PagamentoResponseDTO>> listarPorReserva(@PathVariable Long reservaCodigo) {
        Reserva reserva = reservaService.buscarPorCodigo(reservaCodigo);
        clienteAutenticadoService.validarAcessoReserva(reserva);
        List<Pagamento> pagamentos = pagamentoService.listarPorReserva(reservaCodigo);
        return ResponseEntity.ok(pagamentos.stream().map(PagamentoResponseDTO::fromEntity).toList());
    }
}
