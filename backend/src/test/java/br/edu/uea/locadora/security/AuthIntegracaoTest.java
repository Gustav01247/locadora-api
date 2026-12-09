package br.edu.uea.locadora.security;

import br.edu.uea.locadora.dto.LoginRequestDTO;
import br.edu.uea.locadora.dto.UsuarioRequestDTO;
import br.edu.uea.locadora.dto.VeiculoRequestDTO;
import br.edu.uea.locadora.model.Categoria;
import br.edu.uea.locadora.model.Permissao;
import br.edu.uea.locadora.model.Usuario;
import br.edu.uea.locadora.model.enums.StatusVeiculo;
import br.edu.uea.locadora.repository.CategoriaRepository;
import br.edu.uea.locadora.repository.PermissaoRepository;
import br.edu.uea.locadora.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("dev")
@Transactional
class AuthIntegracaoTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PermissaoRepository permissaoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    private Long categoriaCodigo;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .build();

        // Configura permissões
        Permissao roleAdmin = permissaoRepository.findByNome("ROLE_ADMIN")
                .orElseGet(() -> permissaoRepository.save(new Permissao("ROLE_ADMIN")));
        Permissao roleAtendente = permissaoRepository.findByNome("ROLE_ATENDENTE")
                .orElseGet(() -> permissaoRepository.save(new Permissao("ROLE_ATENDENTE")));
        Permissao roleCliente = permissaoRepository.findByNome("ROLE_CLIENTE")
                .orElseGet(() -> permissaoRepository.save(new Permissao("ROLE_CLIENTE")));

        // Cria usuários de teste se não existirem
        if (!usuarioRepository.existsByEmail("admin.test@locadora.uea.edu.br")) {
            usuarioRepository.save(new Usuario(
                    "Admin Teste",
                    "admin.test@locadora.uea.edu.br",
                    passwordEncoder.encode("senha123"),
                    Set.of(roleAdmin)
            ));
        }

        if (!usuarioRepository.existsByEmail("atendente.test@locadora.uea.edu.br")) {
            usuarioRepository.save(new Usuario(
                    "Atendente Teste",
                    "atendente.test@locadora.uea.edu.br",
                    passwordEncoder.encode("senha123"),
                    Set.of(roleAtendente)
            ));
        }

        if (!usuarioRepository.existsByEmail("cliente.test@locadora.uea.edu.br")) {
            usuarioRepository.save(new Usuario(
                    "Cliente Teste",
                    "cliente.test@locadora.uea.edu.br",
                    passwordEncoder.encode("senha123"),
                    Set.of(roleCliente)
            ));
        }

        Categoria categoria = new Categoria("Hatch Teste", new BigDecimal("100.00"));
        categoria = categoriaRepository.save(categoria);
        this.categoriaCodigo = categoria.getCodigo();
    }

    private String obterToken(String email, String senha) throws Exception {
        LoginRequestDTO login = new LoginRequestDTO(email, senha);
        MvcResult result = mockMvc.perform(post("/api/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode jsonNode = objectMapper.readTree(result.getResponse().getContentAsString());
        return jsonNode.get("accessToken").asText();
    }

    @Test
    @DisplayName("Deve emitir token JWT válido para credenciais corretas via /api/auth/token")
    void deveEmitirTokenParaCredenciaisValidas() throws Exception {
        LoginRequestDTO login = new LoginRequestDTO("admin.test@locadora.uea.edu.br", "senha123");

        mockMvc.perform(post("/api/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo", is("Bearer")))
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andExpect(jsonPath("$.expiresInSeconds", is(900)))
                .andExpect(jsonPath("$.email", is("admin.test@locadora.uea.edu.br")))
                .andExpect(jsonPath("$.roles[0]", is("ROLE_ADMIN")));
    }

    @Test
    @DisplayName("Deve rejeitar autenticação com senha incorreta retornando 401")
    void deveRejeitarSenhaIncorreta() throws Exception {
        LoginRequestDTO login = new LoginRequestDTO("admin.test@locadora.uea.edu.br", "senhaErrada");

        mockMvc.perform(post("/api/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Deve rejeitar requisição protegida sem token retornando 401")
    void deveRetornar401SemToken() throws Exception {
        mockMvc.perform(get("/api/usuarios"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)));
    }

    @Test
    @DisplayName("Deve permitir acesso a /api/usuarios para usuário com perfil ROLE_ADMIN")
    void devePermitirAdminAcessarUsuarios() throws Exception {
        String tokenAdmin = obterToken("admin.test@locadora.uea.edu.br", "senha123");

        mockMvc.perform(get("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo", notNullValue()));
    }

    @Test
    @DisplayName("Deve negar acesso (403) a /api/usuarios para usuário com perfil ROLE_CLIENTE")
    void deveNegarAcessoAUsuariosParaCliente() throws Exception {
        String tokenCliente = obterToken("cliente.test@locadora.uea.edu.br", "senha123");

        mockMvc.perform(get("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status", is(403)));
    }

    @Test
    @DisplayName("Deve permitir ao CLIENTE visualizar catálogo de veículos (GET /api/veiculos)")
    void devePermitirClienteVisualizarCatalogo() throws Exception {
        String tokenCliente = obterToken("cliente.test@locadora.uea.edu.br", "senha123");

        mockMvc.perform(get("/api/veiculos")
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo", notNullValue()));
    }

    @Test
    @DisplayName("Deve negar (403) criação de veículo para perfil ROLE_CLIENTE")
    void deveNegarCriacaoVeiculoParaCliente() throws Exception {
        String tokenCliente = obterToken("cliente.test@locadora.uea.edu.br", "senha123");

        VeiculoRequestDTO veiculo = new VeiculoRequestDTO(
                "XYZ1122",
                "Argo Drive",
                "Fiat",
                2023,
                StatusVeiculo.DISPONIVEL,
                categoriaCodigo
        );

        mockMvc.perform(post("/api/veiculos")
                        .header("Authorization", "Bearer " + tokenCliente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(veiculo)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status", is(403)));
    }

    @Test
    @DisplayName("Deve permitir criação de veículo para perfil ROLE_ATENDENTE")
    void devePermitirCriacaoVeiculoParaAtendente() throws Exception {
        String tokenAtendente = obterToken("atendente.test@locadora.uea.edu.br", "senha123");

        VeiculoRequestDTO veiculo = new VeiculoRequestDTO(
                "ATE9988",
                "Mobi Trekking",
                "Fiat",
                2024,
                StatusVeiculo.DISPONIVEL,
                categoriaCodigo
        );

        mockMvc.perform(post("/api/veiculos")
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(veiculo)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.placa", is("ATE9988")));
    }

    @Test
    @DisplayName("Deve validar unicidade de e-mail ao criar usuário retornando 409 Conflict")
    void deveRejeitarEmailDuplicadoParaUsuario() throws Exception {
        String tokenAdmin = obterToken("admin.test@locadora.uea.edu.br", "senha123");

        UsuarioRequestDTO usuarioDuplicado = new UsuarioRequestDTO(
                "Tentativa Duplicada",
                "admin.test@locadora.uea.edu.br",
                "novaSenha123",
                List.of("ROLE_ADMIN")
        );

        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(usuarioDuplicado)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)))
                .andExpect(jsonPath("$.detail", containsString("Já existe um usuário cadastrado com o e-mail")));
    }
}
