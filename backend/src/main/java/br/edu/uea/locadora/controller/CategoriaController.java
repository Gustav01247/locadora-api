package br.edu.uea.locadora.controller;

import br.edu.uea.locadora.dto.CategoriaRequestDTO;
import br.edu.uea.locadora.dto.CategoriaResponseDTO;
import br.edu.uea.locadora.dto.PageResponse;
import br.edu.uea.locadora.model.Categoria;
import br.edu.uea.locadora.service.CategoriaService;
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

@Tag(name = "Categorias", description = "Gerenciamento de categorias de veículos e valores de diárias")
@RestController
@RequestMapping("/api/categorias")
@RequiredArgsConstructor
public class CategoriaController {

    private final CategoriaService categoriaService;

    @Operation(summary = "Criar nova categoria", description = "Cadastra uma categoria de veículo com valor de diária. Requer perfil ROLE_ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Categoria criada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados da categoria inválidos"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado (requer ROLE_ADMIN)")
    })
    @PostMapping
    public ResponseEntity<CategoriaResponseDTO> criar(@RequestBody @Valid CategoriaRequestDTO dto) {
        Categoria categoria = Categoria.builder()
                .nome(dto.nome())
                .valorDiaria(dto.valorDiaria())
                .build();

        Categoria salva = categoriaService.salvar(categoria);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{codigo}")
                .buildAndExpand(salva.getCodigo())
                .toUri();

        return ResponseEntity.created(location).body(CategoriaResponseDTO.fromEntity(salva));
    }

    @Operation(summary = "Listar categorias", description = "Retorna página de categorias cadastradas com paginação. Disponível para todos os perfis autenticados.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listagem de categorias retornada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    @GetMapping
    public ResponseEntity<PageResponse<CategoriaResponseDTO>> listar(
            @Parameter(description = "Número da página (iniciando em 0)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Quantidade de registros por página (máx. 100)") @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PaginationUtils.criarPageable(page, size, Sort.unsorted());
        PageResponse<CategoriaResponseDTO> response = PageResponse.from(
                categoriaService.listarPaginado(pageable),
                CategoriaResponseDTO::fromEntity
        );
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Buscar categoria por código", description = "Retorna os detalhes de uma categoria específica pelo seu código.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Categoria encontrada"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "404", description = "Categoria não encontrada")
    })
    @GetMapping("/{codigo}")
    public ResponseEntity<CategoriaResponseDTO> buscarPorCodigo(@PathVariable Long codigo) {
        Categoria categoria = categoriaService.buscarPorCodigo(codigo);
        return ResponseEntity.ok(CategoriaResponseDTO.fromEntity(categoria));
    }

    @Operation(summary = "Atualizar categoria", description = "Atualiza os dados de uma categoria existente. Requer perfil ROLE_ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Categoria atualizada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados da categoria inválidos"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado (requer ROLE_ADMIN)"),
            @ApiResponse(responseCode = "404", description = "Categoria não encontrada")
    })
    @PutMapping("/{codigo}")
    public ResponseEntity<CategoriaResponseDTO> atualizar(
            @PathVariable Long codigo,
            @RequestBody @Valid CategoriaRequestDTO dto
    ) {
        Categoria dados = Categoria.builder()
                .nome(dto.nome())
                .valorDiaria(dto.valorDiaria())
                .build();

        Categoria atualizada = categoriaService.atualizar(codigo, dados);
        return ResponseEntity.ok(CategoriaResponseDTO.fromEntity(atualizada));
    }

    @Operation(summary = "Excluir categoria", description = "Remove uma categoria existente pelo código. Requer perfil ROLE_ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Categoria excluída com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado (requer ROLE_ADMIN)"),
            @ApiResponse(responseCode = "404", description = "Categoria não encontrada")
    })
    @DeleteMapping("/{codigo}")
    public ResponseEntity<Void> excluir(@PathVariable Long codigo) {
        categoriaService.excluir(codigo);
        return ResponseEntity.noContent().build();
    }
}
