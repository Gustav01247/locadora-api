package br.edu.uea.locadora.security;

import br.edu.uea.locadora.dto.TokenResponseDTO;
import br.edu.uea.locadora.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final UsuarioRepository usuarioRepository;
    private final String issuer;
    private final String audience;
    private final long expirationMinutes;

    public JwtService(
            JwtEncoder jwtEncoder,
            UsuarioRepository usuarioRepository,
            @Value("${locadora.jwt.issuer:locadora-api}") String issuer,
            @Value("${locadora.jwt.audience:locadora-client}") String audience,
            @Value("${locadora.jwt.expiration-minutes:15}") long expirationMinutes) {
        this.jwtEncoder = jwtEncoder;
        this.usuarioRepository = usuarioRepository;
        this.issuer = issuer;
        this.audience = audience;
        this.expirationMinutes = expirationMinutes;
    }

    @Transactional(readOnly = true)
    public TokenResponseDTO gerarToken(Authentication authentication) {
        Instant now = Instant.now();
        long expirationSeconds = expirationMinutes * 60;
        Instant expiresAt = now.plusSeconds(expirationSeconds);

        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        Long clienteCodigo = usuarioRepository.findByEmail(authentication.getName())
                .map(usuario -> usuario.getCliente() != null ? usuario.getCliente().getCodigo() : null)
                .orElse(null);

        JwsHeader jwsHeader = JwsHeader.with(MacAlgorithm.HS256).build();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .expiresAt(expiresAt)
                .subject(authentication.getName())
                .audience(List.of(audience))
                .claim("roles", roles)
                .build();

        JwtEncoderParameters parameters = JwtEncoderParameters.from(jwsHeader, claims);
        String tokenValue = this.jwtEncoder.encode(parameters).getTokenValue();

        return new TokenResponseDTO("Bearer", tokenValue, expirationSeconds, authentication.getName(), roles, clienteCodigo);
    }
}
