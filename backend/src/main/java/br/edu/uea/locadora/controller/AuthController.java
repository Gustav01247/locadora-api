package br.edu.uea.locadora.controller;

import br.edu.uea.locadora.dto.CadastroClienteRequestDTO;
import br.edu.uea.locadora.dto.LoginRequestDTO;
import br.edu.uea.locadora.dto.TokenResponseDTO;
import br.edu.uea.locadora.security.JwtService;
import br.edu.uea.locadora.service.CadastroClienteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Autenticação", description = "Endpoints de login, auto-cadastro de cliente e emissão de tokens JWT")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final CadastroClienteService cadastroClienteService;

    public AuthController(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            CadastroClienteService cadastroClienteService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.cadastroClienteService = cadastroClienteService;
    }

    @Operation(
            summary = "Autenticar usuário e gerar token JWT",
            description = "Recebe e-mail e senha e retorna um token Bearer com validade de 15 minutos. Este endpoint é público e não requer autenticação prévia."
    )
    @SecurityRequirements // Não exige token!
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Autenticação realizada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Formato de requisição inválido ou campos obrigatórios ausentes"),
            @ApiResponse(responseCode = "401", description = "Credenciais inválidas (e-mail ou senha incorretos)")
    })
    @PostMapping({"/token", "/login"})
    public ResponseEntity<TokenResponseDTO> autenticar(@Valid @RequestBody LoginRequestDTO request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.senha())
        );

        TokenResponseDTO tokenResponse = jwtService.gerarToken(authentication);
        return ResponseEntity.ok(tokenResponse);
    }

    @Operation(
            summary = "Auto-cadastro de novo cliente",
            description = "Registra um novo cliente com endereço e conta de acesso vinculada exclusivamente ao perfil ROLE_CLIENTE, retornando o token JWT autenticado."
    )
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cliente cadastrado e autenticado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos ou campos obrigatórios ausentes"),
            @ApiResponse(responseCode = "409", description = "E-mail ou CNH já cadastrado")
    })
    @PostMapping("/registrar")
    public ResponseEntity<TokenResponseDTO> registrar(@Valid @RequestBody CadastroClienteRequestDTO request) {
        cadastroClienteService.registrarCliente(request);
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim(), request.senha())
        );
        TokenResponseDTO tokenResponse = jwtService.gerarToken(authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(tokenResponse);
    }
}

