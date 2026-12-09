package br.edu.uea.locadora.controller;

import br.edu.uea.locadora.dto.FavoritoStatusDTO;
import br.edu.uea.locadora.dto.VeiculoResponseDTO;
import br.edu.uea.locadora.service.ClienteAutenticadoService;
import br.edu.uea.locadora.service.FavoritoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Favoritos", description = "Veículos favoritados pelo cliente autenticado")
@RestController
@RequestMapping("/api/favoritos")
@RequiredArgsConstructor
public class FavoritoController {

    private final FavoritoService favoritoService;
    private final ClienteAutenticadoService clienteAutenticadoService;

    @Operation(summary = "Listar veículos favoritos", description = "Retorna os veículos favoritados pelo cliente autenticado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de veículos favoritos retornada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    @GetMapping
    public ResponseEntity<List<VeiculoResponseDTO>> listarFavoritos() {
        return clienteAutenticadoService.obterClienteCodigoSeVinculado()
                .map(clienteCodigo -> favoritoService.listarVeiculosFavoritos(clienteCodigo)
                        .stream()
                        .map(VeiculoResponseDTO::fromEntity)
                        .toList())
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.ok(List.of()));
    }

    @Operation(summary = "Listar códigos de veículos favoritos", description = "Retorna apenas os códigos dos veículos favoritados pelo cliente autenticado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Códigos retornados com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    @GetMapping("/codigos")
    public ResponseEntity<List<Long>> listarCodigosFavoritos() {
        return clienteAutenticadoService.obterClienteCodigoSeVinculado()
                .map(favoritoService::listarCodigosFavoritos)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.ok(List.of()));
    }

    @Operation(summary = "Favoritar veículo", description = "Marca um veículo como favorito para o cliente autenticado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Veículo favoritado com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Usuário sem cadastro de cliente vinculado"),
            @ApiResponse(responseCode = "404", description = "Veículo não encontrado")
    })
    @PostMapping("/{veiculoCodigo}")
    public ResponseEntity<FavoritoStatusDTO> favoritar(@PathVariable Long veiculoCodigo) {
        Long clienteCodigo = clienteAutenticadoService.obterClienteCodigoAutenticado();
        favoritoService.favoritar(clienteCodigo, veiculoCodigo);
        return ResponseEntity.ok(new FavoritoStatusDTO(veiculoCodigo, true));
    }

    @Operation(summary = "Desfavoritar veículo", description = "Remove um veículo dos favoritos do cliente autenticado.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Veículo removido dos favoritos"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Usuário sem cadastro de cliente vinculado"),
            @ApiResponse(responseCode = "404", description = "Veículo não encontrado")
    })
    @DeleteMapping("/{veiculoCodigo}")
    public ResponseEntity<Void> desfavoritar(@PathVariable Long veiculoCodigo) {
        Long clienteCodigo = clienteAutenticadoService.obterClienteCodigoAutenticado();
        favoritoService.desfavoritar(clienteCodigo, veiculoCodigo);
        return ResponseEntity.noContent().build();
    }
}
