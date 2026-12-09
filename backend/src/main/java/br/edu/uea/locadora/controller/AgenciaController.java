package br.edu.uea.locadora.controller;

import br.edu.uea.locadora.dto.AgenciaRequestDTO;
import br.edu.uea.locadora.dto.AgenciaResponseDTO;
import br.edu.uea.locadora.model.Agencia;
import br.edu.uea.locadora.service.AgenciaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
import java.util.List;

@Tag(name = "Agências", description = "Unidades físicas e horários de atendimento para retirada e devolução")
@RestController
@RequestMapping("/api/agencias")
@RequiredArgsConstructor
public class AgenciaController {

    private final AgenciaService agenciaService;

    @Operation(summary = "Listar agências", description = "Lista as agências disponíveis para retirada e devolução.")
    @GetMapping
    public ResponseEntity<List<AgenciaResponseDTO>> listar(
            @RequestParam(defaultValue = "false") boolean incluirInativas
    ) {
        List<Agencia> lista = incluirInativas ? agenciaService.listarTodas() : agenciaService.listarAtivas();
        return ResponseEntity.ok(lista.stream().map(AgenciaResponseDTO::fromEntity).toList());
    }

    @Operation(summary = "Buscar agência por código")
    @GetMapping("/{codigo}")
    public ResponseEntity<AgenciaResponseDTO> buscarPorCodigo(@PathVariable Long codigo) {
        return ResponseEntity.ok(AgenciaResponseDTO.fromEntity(agenciaService.buscarPorCodigo(codigo)));
    }

    @Operation(summary = "Cadastrar agência", description = "Requer perfil ROLE_ADMIN.")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<AgenciaResponseDTO> criar(@RequestBody @Valid AgenciaRequestDTO dto) {
        Agencia agencia = Agencia.builder()
                .nome(dto.nome())
                .cidade(dto.cidade())
                .estado(dto.estado().toUpperCase())
                .endereco(dto.endereco())
                .telefone(dto.telefone())
                .horarioAbertura(dto.horarioAbertura())
                .horarioFechamento(dto.horarioFechamento())
                .ativa(dto.ativa() != null ? dto.ativa() : true)
                .build();
        Agencia salva = agenciaService.salvar(agencia);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{codigo}")
                .buildAndExpand(salva.getCodigo())
                .toUri();
        return ResponseEntity.created(location).body(AgenciaResponseDTO.fromEntity(salva));
    }

    @Operation(summary = "Atualizar agência", description = "Requer perfil ROLE_ADMIN.")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{codigo}")
    public ResponseEntity<AgenciaResponseDTO> atualizar(
            @PathVariable Long codigo,
            @RequestBody @Valid AgenciaRequestDTO dto
    ) {
        Agencia dados = Agencia.builder()
                .nome(dto.nome())
                .cidade(dto.cidade())
                .estado(dto.estado())
                .endereco(dto.endereco())
                .telefone(dto.telefone())
                .horarioAbertura(dto.horarioAbertura())
                .horarioFechamento(dto.horarioFechamento())
                .ativa(dto.ativa())
                .build();
        return ResponseEntity.ok(AgenciaResponseDTO.fromEntity(agenciaService.atualizar(codigo, dados)));
    }
}
