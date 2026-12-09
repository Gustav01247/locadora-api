package br.edu.uea.locadora.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.OctetSequenceKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Value("${locadora.jwt.secret}")
    private String jwtSecret;

    @Value("${locadora.jwt.issuer:locadora-api}")
    private String issuer;

    @Value("${locadora.jwt.audience:locadora-client}")
    private String audience;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    @Bean
    public SecretKey secretKey() {
        byte[] decodedKey = Base64.getDecoder().decode(jwtSecret.trim());
        if (decodedKey.length < 32) {
            throw new IllegalArgumentException("O segredo JWT em Base64 deve possuir no mínimo 32 bytes decodificados (256 bits).");
        }
        return new SecretKeySpec(decodedKey, "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey secretKey) {
        JWK jwk = new OctetSequenceKey.Builder(secretKey)
                .algorithm(JWSAlgorithm.HS256)
                .build();
        JWKSource<SecurityContext> jwkSource = new ImmutableJWKSet<>(new JWKSet(jwk));
        return new NimbusJwtEncoder(jwkSource);
    }

    @Bean
    public JwtDecoder jwtDecoder(SecretKey secretKey) {
        NimbusJwtDecoder jwtDecoder = NimbusJwtDecoder.withSecretKey(secretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        OAuth2TokenValidator<Jwt> defaultValidator = JwtValidators.createDefaultWithIssuer(issuer);
        OAuth2TokenValidator<Jwt> audienceValidator = new JwtAudienceValidator(audience);
        OAuth2TokenValidator<Jwt> combinedValidator = new DelegatingOAuth2TokenValidator<>(defaultValidator, audienceValidator);

        jwtDecoder.setJwtValidator(combinedValidator);
        return jwtDecoder;
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
        authoritiesConverter.setAuthoritiesClaimName("roles");
        authoritiesConverter.setAuthorityPrefix(""); // Sem prefixo duplicado (as roles já possuem ROLE_)

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
        return converter;
    }

    @Bean
    public AuthenticationEntryPoint customAuthenticationEntryPoint() {
        return (request, response, authException) -> {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            String detail = authException.getMessage() != null ? authException.getMessage().replace("\"", "\\\"") : "Acesso não autenticado ou token ausente/inválido.";
            String body = String.format("""
                {
                  "type": "about:blank",
                  "title": "Unauthorized",
                  "status": 401,
                  "detail": "%s",
                  "instance": "%s"
                }
                """, detail, request.getRequestURI());
            response.getWriter().write(body);
        };
    }

    @Bean
    public AccessDeniedHandler customAccessDeniedHandler() {
        return (request, response, accessDeniedException) -> {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            String body = String.format("""
                {
                  "type": "about:blank",
                  "title": "Forbidden",
                  "status": 403,
                  "detail": "Você não possui permissão para acessar este recurso.",
                  "instance": "%s"
                }
                """, request.getRequestURI());
            response.getWriter().write(body);
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtAuthenticationConverter,
            AuthenticationEntryPoint customAuthenticationEntryPoint,
            AccessDeniedHandler customAccessDeniedHandler) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(headers -> headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::disable))
                .authorizeHttpRequests(auth -> auth
                        // Endpoints públicos de autenticação e documentação OpenAPI / Swagger
                        .requestMatchers(HttpMethod.POST, "/api/auth/**").permitAll()
                        .requestMatchers("/h2-console/**").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/v3/api-docs.yaml", "/swagger-ui/**", "/swagger-ui.html", "/swagger-resources/**", "/webjars/**").permitAll()

                        // ADMIN: Gerenciamento total de /api/usuarios
                        .requestMatchers("/api/usuarios/**").hasRole("ADMIN")

                        // Categorias: Visualização para todos (CLIENTE, ATENDENTE, ADMIN); Gestão para ADMIN
                        .requestMatchers(HttpMethod.GET, "/api/categorias/**").hasAnyRole("ADMIN", "ATENDENTE", "CLIENTE")
                        .requestMatchers("/api/categorias/**").hasRole("ADMIN")

                        // Veículos: Catálogo para todos; Gestão operacional para ADMIN e ATENDENTE
                        .requestMatchers(HttpMethod.GET, "/api/veiculos/**").hasAnyRole("ADMIN", "ATENDENTE", "CLIENTE")
                        .requestMatchers("/api/veiculos/**").hasAnyRole("ADMIN", "ATENDENTE")

                        // Favoritos de veículos do cliente autenticado
                        .requestMatchers("/api/favoritos/**").hasAnyRole("ADMIN", "ATENDENTE", "CLIENTE")

                        // Agências: Consulta para todos os perfis autenticados; gestão para ADMIN
                        .requestMatchers(HttpMethod.GET, "/api/agencias/**").hasAnyRole("ADMIN", "ATENDENTE", "CLIENTE")
                        .requestMatchers("/api/agencias/**").hasRole("ADMIN")

                        // Dashboard financeiro/operacional para ADMIN e ATENDENTE
                        .requestMatchers("/api/dashboard/**").hasAnyRole("ADMIN", "ATENDENTE")

                        // Clientes: Gestão operacional para ADMIN e ATENDENTE
                        .requestMatchers("/api/clientes/**").hasAnyRole("ADMIN", "ATENDENTE")

                        // Reservas: Retirada/devolução para ATENDENTE e ADMIN
                        .requestMatchers(HttpMethod.POST, "/api/reservas/*/retirada", "/api/reservas/*/devolucao").hasAnyRole("ADMIN", "ATENDENTE")
                        // Criação, consulta e cancelamento: CLIENTE, ATENDENTE e ADMIN
                        .requestMatchers(HttpMethod.PUT, "/api/reservas/*/cancelar").hasAnyRole("ADMIN", "ATENDENTE", "CLIENTE")
                        .requestMatchers(HttpMethod.POST, "/api/reservas/*/pagamentos").hasAnyRole("ADMIN", "ATENDENTE", "CLIENTE")
                        .requestMatchers("/api/reservas/**").hasAnyRole("ADMIN", "ATENDENTE", "CLIENTE")

                        // Pagamentos: Consulta e registro
                        .requestMatchers("/api/pagamentos/**").hasAnyRole("ADMIN", "ATENDENTE", "CLIENTE")

                        // Demais rotas exigem autenticação
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
                        .authenticationEntryPoint(customAuthenticationEntryPoint)
                        .accessDeniedHandler(customAccessDeniedHandler)
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(customAuthenticationEntryPoint)
                        .accessDeniedHandler(customAccessDeniedHandler)
                )
                .build();
    }
}
