package br.edu.uea.locadora.dto;

import java.util.List;

public record UsuarioResponseDTO(
        Long codigo,
        String nome,
        String email,
        List<String> permissoes
) {}
