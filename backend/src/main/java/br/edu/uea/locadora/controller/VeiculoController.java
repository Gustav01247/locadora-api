package br.edu.uea.locadora.controller;

import br.edu.uea.locadora.dto.PageResponse;
import br.edu.uea.locadora.dto.VeiculoRequestDTO;
import br.edu.uea.locadora.dto.VeiculoResponseDTO;
import br.edu.uea.locadora.model.Categoria;
import br.edu.uea.locadora.model.Veiculo;
import br.edu.uea.locadora.model.enums.StatusVeiculo;
import br.edu.uea.locadora.repository.spec.VeiculoSpecification;
import br.edu.uea.locadora.service.ClienteAutenticadoService;
import br.edu.uea.locadora.service.VeiculoService;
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
import org.springframework.web.bind.annotation.DeleteMapping;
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
import java.time.Clock;
import java.time.LocalDate;

@Tag(name = "Veículos", description = "Gerenciamento da frota de veículos, filtros dinâmicos e disponibilidade")
@RestController
@RequestMapping("/api/veiculos")
@RequiredArgsConstructor
public class VeiculoController {

    private final VeiculoService veiculoService;
    private final ClienteAutenticadoService clienteAutenticadoService;
    private final Clock clock;

    @Operation(summary = "Cadastrar veículo", description = "Adiciona um veículo à frota. Requer perfil ROLE_ADMIN ou ROLE_ATENDENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Veículo cadastrado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados do veículo inválidos"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado"),
            @ApiResponse(responseCode = "404", description = "Categoria informada não encontrada"),
            @ApiResponse(responseCode = "409", description = "Placa já cadastrada")
    })
    @PostMapping
    public ResponseEntity<VeiculoResponseDTO> criar(@RequestBody @Valid VeiculoRequestDTO dto) {
        Veiculo veiculo = Veiculo.builder()
                .placa(dto.placa())
                .modelo(dto.modelo())
                .marca(dto.marca())
                .ano(dto.ano())
                .status(dto.status() != null ? dto.status() : StatusVeiculo.DISPONIVEL)
                .categoria(Categoria.builder().codigo(dto.categoriaCodigo()).build())
                .imagemUrl(dto.imagemUrl())
                .cambio(dto.cambio())
                .lugares(dto.lugares())
                .portas(dto.portas())
                .capacidadeMalas(dto.capacidadeMalas())
                .combustivel(dto.combustivel())
                .arCondicionado(dto.arCondicionado())
                .build();

        Veiculo salvo = veiculoService.salvar(veiculo);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{codigo}")
                .buildAndExpand(salvo.getCodigo())
                .toUri();

        return ResponseEntity.created(location).body(VeiculoResponseDTO.fromEntity(salvo));
    }

    @Operation(summary = "Listar veículos com filtros dinâmicos", description = "Consulta paginada da frota combinando filtros opcionais por categoria, status, modelo, favoritos e disponibilidade por período.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listagem de veículos retornada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Período de disponibilidade inválido ou incompleto"),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    @GetMapping
    public ResponseEntity<PageResponse<VeiculoResponseDTO>> listar(
            @Parameter(description = "Filtrar por código da categoria") @RequestParam(required = false) Long categoriaCodigo,
            @Parameter(description = "Filtrar por status do veículo (DISPONIVEL, RESERVADO, EM_USO, INATIVO)") @RequestParam(required = false) StatusVeiculo status,
            @Parameter(description = "Filtrar por parte do modelo") @RequestParam(required = false) String modelo,
            @Parameter(description = "Quando true, retorna apenas veículos favoritados pelo cliente autenticado") @RequestParam(required = false) Boolean apenasFavoritos,
            @Parameter(description = "Data de retirada desejada (AAAA-MM-DD) para filtrar veículos livres no período") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataRetirada,
            @Parameter(description = "Data de devolução desejada (AAAA-MM-DD) para filtrar veículos livres no período") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataDevolucao,
            @Parameter(description = "Número da página (iniciando em 0)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Quantidade de registros por página (máx. 100)") @RequestParam(defaultValue = "20") int size
    ) {
        validarPeriodoDisponibilidade(dataRetirada, dataDevolucao);

        Long clienteCodigoFavorito = Boolean.TRUE.equals(apenasFavoritos)
                ? clienteAutenticadoService.obterClienteCodigoSeVinculado().orElse(null)
                : null;
        Specification<Veiculo> spec = VeiculoSpecification.comFiltros(
                categoriaCodigo,
                status,
                modelo,
                apenasFavoritos,
                clienteCodigoFavorito,
                dataRetirada,
                dataDevolucao
        );
        Pageable pageable = PaginationUtils.criarPageable(page, size, Sort.unsorted());

        PageResponse<VeiculoResponseDTO> response = PageResponse.from(
                veiculoService.listar(spec, pageable),
                VeiculoResponseDTO::fromEntity
        );
        return ResponseEntity.ok(response);
    }

    private void validarPeriodoDisponibilidade(LocalDate dataRetirada, LocalDate dataDevolucao) {
        if (dataRetirada == null && dataDevolucao == null) {
            return;
        }
        if (dataRetirada == null || dataDevolucao == null) {
            throw new IllegalArgumentException("Informe tanto dataRetirada quanto dataDevolucao para verificar disponibilidade por período.");
        }
        LocalDate hoje = LocalDate.now(clock);
        if (dataRetirada.isBefore(hoje)) {
            throw new IllegalArgumentException("A data de retirada não pode ser anterior à data atual (" + hoje + ").");
        }
        if (!dataRetirada.isBefore(dataDevolucao)) {
            throw new IllegalArgumentException("A data de retirada deve ser estritamente anterior à data de devolução.");
        }
    }

    @Operation(summary = "Buscar veículo por código", description = "Retorna os detalhes de um veículo específico pelo código.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Veículo encontrado"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "404", description = "Veículo não encontrado")
    })
    @GetMapping("/{codigo}")
    public ResponseEntity<VeiculoResponseDTO> buscarPorCodigo(@PathVariable Long codigo) {
        Veiculo veiculo = veiculoService.buscarPorCodigo(codigo);
        return ResponseEntity.ok(VeiculoResponseDTO.fromEntity(veiculo));
    }

    @Operation(summary = "Atualizar veículo", description = "Atualiza os dados cadastrais e status do veículo. Requer perfil ROLE_ADMIN ou ROLE_ATENDENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Veículo atualizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados do veículo inválidos"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado"),
            @ApiResponse(responseCode = "404", description = "Veículo ou categoria não encontrado"),
            @ApiResponse(responseCode = "409", description = "Conflito de placa duplicada")
    })
    @PutMapping("/{codigo}")
    public ResponseEntity<VeiculoResponseDTO> atualizar(
            @PathVariable Long codigo,
            @RequestBody @Valid VeiculoRequestDTO dto
    ) {
        Veiculo dados = Veiculo.builder()
                .placa(dto.placa())
                .modelo(dto.modelo())
                .marca(dto.marca())
                .ano(dto.ano())
                .status(dto.status())
                .categoria(Categoria.builder().codigo(dto.categoriaCodigo()).build())
                .imagemUrl(dto.imagemUrl())
                .cambio(dto.cambio())
                .lugares(dto.lugares())
                .portas(dto.portas())
                .capacidadeMalas(dto.capacidadeMalas())
                .combustivel(dto.combustivel())
                .arCondicionado(dto.arCondicionado())
                .build();

        Veiculo atualizado = veiculoService.atualizar(codigo, dados);
        return ResponseEntity.ok(VeiculoResponseDTO.fromEntity(atualizado));
    }

    @Operation(summary = "Excluir veículo", description = "Remove um veículo da frota. Requer perfil ROLE_ADMIN ou ROLE_ATENDENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Veículo excluído com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado"),
            @ApiResponse(responseCode = "404", description = "Veículo não encontrado")
    })
    @DeleteMapping("/{codigo}")
    public ResponseEntity<Void> excluir(@PathVariable Long codigo) {
        veiculoService.excluir(codigo);
        return ResponseEntity.noContent().build();
    }
}

