package br.edu.uea.locadora.controller;

import br.edu.uea.locadora.dto.PageResponse;
import br.edu.uea.locadora.dto.UsuarioAtualizacaoRequestDTO;
import br.edu.uea.locadora.dto.UsuarioRequestDTO;
import br.edu.uea.locadora.dto.UsuarioResponseDTO;
import br.edu.uea.locadora.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.SortDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@Tag(name = "Usuários", description = "Gerenciamento de operadores e permissões de acesso ao sistema (exclusivo para ROLE_ADMIN)")
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @Operation(summary = "Cadastrar usuário", description = "Cadastra um novo operador ou usuário no sistema. Requer perfil ROLE_ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Usuário cadastrado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados do usuário inválidos"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado (requer ROLE_ADMIN)"),
            @ApiResponse(responseCode = "409", description = "E-mail já cadastrado")
    })
    @PostMapping
    public ResponseEntity<UsuarioResponseDTO> cadastrar(@Valid @RequestBody UsuarioRequestDTO dto) {
        UsuarioResponseDTO response = usuarioService.cadastrar(dto);
        URI uri = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{codigo}")
                .buildAndExpand(response.codigo())
                .toUri();
        return ResponseEntity.created(uri).body(response);
    }

    @Operation(summary = "Listar usuários", description = "Retorna lista paginada de todos os usuários do sistema. Requer perfil ROLE_ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listagem de usuários retornada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado (requer ROLE_ADMIN)")
    })
    @GetMapping
    public ResponseEntity<PageResponse<UsuarioResponseDTO>> listar(
            @Parameter(description = "Configuração de paginação e ordenação")
            @PageableDefault(size = 20)
            @SortDefault(sort = "codigo", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(usuarioService.listar(pageable));
    }

    @Operation(summary = "Buscar usuário por código", description = "Retorna os dados cadastrais do usuário pelo código. Requer perfil ROLE_ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuário encontrado"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado (requer ROLE_ADMIN)"),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    @GetMapping("/{codigo}")
    public ResponseEntity<UsuarioResponseDTO> buscarPorCodigo(@PathVariable Long codigo) {
        return ResponseEntity.ok(usuarioService.buscarPorCodigo(codigo));
    }

    @Operation(summary = "Atualizar usuário", description = "Atualiza nome, e-mail, senha ou permissões do usuário. Requer perfil ROLE_ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuário atualizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado (requer ROLE_ADMIN)"),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado"),
            @ApiResponse(responseCode = "409", description = "E-mail já pertence a outro usuário")
    })
    @PutMapping("/{codigo}")
    public ResponseEntity<UsuarioResponseDTO> atualizar(
            @PathVariable Long codigo,
            @Valid @RequestBody UsuarioAtualizacaoRequestDTO dto) {
        return ResponseEntity.ok(usuarioService.atualizar(codigo, dto));
    }

    @Operation(summary = "Excluir usuário", description = "Remove um usuário pelo código. Requer perfil ROLE_ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Usuário excluído com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Acesso negado (requer ROLE_ADMIN)"),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    @DeleteMapping("/{codigo}")
    public ResponseEntity<Void> excluir(@PathVariable Long codigo) {
        usuarioService.excluir(codigo);
        return ResponseEntity.noContent().build();
    }
}

