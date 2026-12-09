package br.edu.uea.locadora.controller;

import br.edu.uea.locadora.dto.ClienteAtivoRequestDTO;
import br.edu.uea.locadora.dto.ClienteRequestDTO;
import br.edu.uea.locadora.dto.ClienteResponseDTO;
import br.edu.uea.locadora.dto.PageResponse;
import br.edu.uea.locadora.model.Cliente;
import br.edu.uea.locadora.repository.spec.ClienteSpecification;
import br.edu.uea.locadora.service.ClienteService;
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
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@Tag(name = "Clientes", description = "Cadastro e gerenciamento de clientes com endereço embutido")
@RestController
@RequestMapping("/api/clientes")
@RequiredArgsConstructor
public class ClienteController {

    private final ClienteService clienteService;

    @Operation(summary = "Cadastrar cliente", description = "Cadastra um novo cliente com endereço embutido e validação de CNH única. Requer perfil ROLE_ADMIN ou ROLE_ATENDENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cliente cadastrado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados do cliente inválidos"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado"),
            @ApiResponse(responseCode = "409", description = "CNH já cadastrada no sistema")
    })
    @PostMapping
    public ResponseEntity<ClienteResponseDTO> criar(@RequestBody @Valid ClienteRequestDTO dto) {
        Cliente cliente = Cliente.builder()
                .nome(dto.nome())
                .cnh(dto.cnh())
                .telefone(dto.telefone())
                .ativo(dto.ativo() != null ? dto.ativo() : true)
                .endereco(dto.endereco().toEntity())
                .build();

        Cliente salvo = clienteService.salvar(cliente);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{codigo}")
                .buildAndExpand(salvo.getCodigo())
                .toUri();

        return ResponseEntity.created(location).body(ClienteResponseDTO.fromEntity(salvo));
    }

    @Operation(summary = "Listar clientes com filtros dinâmicos", description = "Consulta paginada de clientes com busca parcial por nome ou CNH exata.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listagem de clientes retornada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado")
    })
    @GetMapping
    public ResponseEntity<PageResponse<ClienteResponseDTO>> listar(
            @Parameter(description = "Buscar por parte do nome") @RequestParam(required = false) String nome,
            @Parameter(description = "Buscar por CNH exata") @RequestParam(required = false) String cnh,
            @Parameter(description = "Número da página (iniciando em 0)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Quantidade de registros por página (máx. 100)") @RequestParam(defaultValue = "20") int size
    ) {
        Specification<Cliente> spec = ClienteSpecification.comFiltros(nome, cnh);
        Pageable pageable = PaginationUtils.criarPageable(page, size, Sort.unsorted());

        PageResponse<ClienteResponseDTO> response = PageResponse.from(
                clienteService.listar(spec, pageable),
                ClienteResponseDTO::fromEntity
        );
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Buscar cliente por código", description = "Retorna os detalhes cadastrais de um cliente pelo código.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cliente encontrado"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado"),
            @ApiResponse(responseCode = "404", description = "Cliente não encontrado")
    })
    @GetMapping("/{codigo}")
    public ResponseEntity<ClienteResponseDTO> buscarPorCodigo(@PathVariable Long codigo) {
        Cliente cliente = clienteService.buscarPorCodigo(codigo);
        return ResponseEntity.ok(ClienteResponseDTO.fromEntity(cliente));
    }

    @Operation(summary = "Atualizar cliente", description = "Atualiza os dados cadastrais do cliente. Requer perfil ROLE_ADMIN ou ROLE_ATENDENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cliente atualizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado"),
            @ApiResponse(responseCode = "404", description = "Cliente não encontrado"),
            @ApiResponse(responseCode = "409", description = "Conflito de CNH já existente")
    })
    @PutMapping("/{codigo}")
    public ResponseEntity<ClienteResponseDTO> atualizar(
            @PathVariable Long codigo,
            @RequestBody @Valid ClienteRequestDTO dto
    ) {
        Cliente dados = Cliente.builder()
                .nome(dto.nome())
                .cnh(dto.cnh())
                .telefone(dto.telefone())
                .ativo(dto.ativo())
                .endereco(dto.endereco().toEntity())
                .build();

        Cliente atualizado = clienteService.atualizar(codigo, dados);
        return ResponseEntity.ok(ClienteResponseDTO.fromEntity(atualizado));
    }

    @Operation(summary = "Ativar ou inativar cliente", description = "Altera o status ativo/inativo do cliente. Clientes inativos não podem realizar novas reservas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Status do cliente alterado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Requisição inválida"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado"),
            @ApiResponse(responseCode = "404", description = "Cliente não encontrado")
    })
    @PatchMapping("/{codigo}/ativo")
    public ResponseEntity<ClienteResponseDTO> alterarStatusAtivo(
            @PathVariable Long codigo,
            @RequestBody @Valid ClienteAtivoRequestDTO dto
    ) {
        Cliente atualizado = clienteService.alterarStatusAtivo(codigo, dto.ativo());
        return ResponseEntity.ok(ClienteResponseDTO.fromEntity(atualizado));
    }

    @Operation(summary = "Excluir cliente", description = "Remove o cliente pelo código. Requer perfil ROLE_ADMIN ou ROLE_ATENDENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Cliente excluído com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado"),
            @ApiResponse(responseCode = "404", description = "Cliente não encontrado")
    })
    @DeleteMapping("/{codigo}")
    public ResponseEntity<Void> excluir(@PathVariable Long codigo) {
        clienteService.excluir(codigo);
        return ResponseEntity.noContent().build();
    }
}

