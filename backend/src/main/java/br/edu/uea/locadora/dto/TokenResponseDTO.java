package br.edu.uea.locadora.dto;

import java.util.List;

public record TokenResponseDTO(
        String tipo,
        String accessToken,
        Long expiresInSeconds,
        String email,
        List<String> roles,
        Long clienteCodigo
) {}
