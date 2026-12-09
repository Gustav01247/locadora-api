package br.edu.uea.locadora.controller;

import br.edu.uea.locadora.dto.LoginRequestDTO;
import br.edu.uea.locadora.model.Categoria;
import br.edu.uea.locadora.model.Cliente;
import br.edu.uea.locadora.model.Endereco;
import br.edu.uea.locadora.model.Permissao;
import br.edu.uea.locadora.model.Usuario;
import br.edu.uea.locadora.model.Veiculo;
import br.edu.uea.locadora.model.enums.StatusVeiculo;
import br.edu.uea.locadora.repository.CategoriaRepository;
import br.edu.uea.locadora.repository.ClienteRepository;
import br.edu.uea.locadora.repository.PermissaoRepository;
import br.edu.uea.locadora.repository.UsuarioRepository;
import br.edu.uea.locadora.repository.VeiculoRepository;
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
import java.util.Set;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("dev")
@Transactional
class FavoritoIntegracaoTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PermissaoRepository permissaoRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private VeiculoRepository veiculoRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    private Long veiculo1Codigo;
    private Long veiculo2Codigo;
    private Long categoriaCodigo;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .build();

        Permissao roleAdmin = permissaoRepository.findByNome("ROLE_ADMIN")
                .orElseGet(() -> permissaoRepository.save(new Permissao("ROLE_ADMIN")));
        Permissao roleCliente = permissaoRepository.findByNome("ROLE_CLIENTE")
                .orElseGet(() -> permissaoRepository.save(new Permissao("ROLE_CLIENTE")));

        if (!usuarioRepository.existsByEmail("admin.fav@locadora.uea.edu.br")) {
            usuarioRepository.save(new Usuario(
                    "Admin Fav",
                    "admin.fav@locadora.uea.edu.br",
                    passwordEncoder.encode("senha123"),
                    Set.of(roleAdmin)
            ));
        }

        Cliente clienteA = clienteRepository.save(Cliente.builder()
                .nome("Cliente Fav A")
                .cnh("FAV10000001")
                .telefone("92991110001")
                .ativo(true)
                .endereco(new Endereco("Rua A", "10", null, "Centro", "69000001", "Manaus", "AM"))
                .build());
        Usuario userA = new Usuario(
                "Cliente Fav A",
                "clientea.fav@locadora.uea.edu.br",
                passwordEncoder.encode("senha123"),
                Set.of(roleCliente)
        );
        userA.setCliente(clienteA);
        usuarioRepository.save(userA);

        Cliente clienteB = clienteRepository.save(Cliente.builder()
                .nome("Cliente Fav B")
                .cnh("FAV10000002")
                .telefone("92991110002")
                .ativo(true)
                .endereco(new Endereco("Rua B", "20", null, "Centro", "69000002", "Manaus", "AM"))
                .build());
        Usuario userB = new Usuario(
                "Cliente Fav B",
                "clienteb.fav@locadora.uea.edu.br",
                passwordEncoder.encode("senha123"),
                Set.of(roleCliente)
        );
        userB.setCliente(clienteB);
        usuarioRepository.save(userB);

        Categoria cat = categoriaRepository.save(new Categoria("Categoria Fav", new BigDecimal("140.00")));
        this.categoriaCodigo = cat.getCodigo();

        Veiculo v1 = veiculoRepository.save(Veiculo.builder()
                .placa("FAV1A01")
                .marca("Fiat")
                .modelo("Pulse Audace")
                .ano(2025)
                .status(StatusVeiculo.DISPONIVEL)
                .categoria(cat)
                .build());
        Veiculo v2 = veiculoRepository.save(Veiculo.builder()
                .placa("FAV2B02")
                .marca("Volkswagen")
                .modelo("Nivus Highline")
                .ano(2025)
                .status(StatusVeiculo.DISPONIVEL)
                .categoria(cat)
                .build());

        this.veiculo1Codigo = v1.getCodigo();
        this.veiculo2Codigo = v2.getCodigo();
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
    @DisplayName("Deve exigir autenticação para acessar /api/favoritos")
    void deveExigirAutenticacao() throws Exception {
        mockMvc.perform(get("/api/favoritos"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Deve permitir ao cliente favoritar, listar, filtrar em /api/veiculos?apenasFavoritos=true e desfavoritar")
    void deveExecutarCicloCompletoFavoritosPorCliente() throws Exception {
        String tokenA = obterToken("clientea.fav@locadora.uea.edu.br", "senha123");
        String tokenB = obterToken("clienteb.fav@locadora.uea.edu.br", "senha123");

        // Favoritar veículo 1 (e repetir idempotente)
        mockMvc.perform(post("/api/favoritos/{veiculoCodigo}", veiculo1Codigo)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.veiculoCodigo", is(veiculo1Codigo.intValue())))
                .andExpect(jsonPath("$.favorito", is(true)));

        mockMvc.perform(post("/api/favoritos/{veiculoCodigo}", veiculo1Codigo)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.favorito", is(true)));

        // Listar códigos e veículos do cliente A
        mockMvc.perform(get("/api/favoritos/codigos")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$", contains(veiculo1Codigo.intValue())));

        mockMvc.perform(get("/api/favoritos")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].placa", is("FAV1A01")));

        // Filtrar /api/veiculos?apenasFavoritos=true deve retornar apenas o favorito do cliente A
        mockMvc.perform(get("/api/veiculos")
                        .param("apenasFavoritos", "true")
                        .param("categoriaCodigo", categoriaCodigo.toString())
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo", hasSize(1)))
                .andExpect(jsonPath("$.conteudo[0].codigo", is(veiculo1Codigo.intValue())));

        // Isolamento: cliente B não enxerga favorito do cliente A
        mockMvc.perform(get("/api/favoritos/codigos")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/veiculos")
                        .param("apenasFavoritos", "true")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo", hasSize(0)));

        // Desfavoritar
        mockMvc.perform(delete("/api/favoritos/{veiculoCodigo}", veiculo1Codigo)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/favoritos/codigos")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("Deve retornar 404 ao favoritar veículo inexistente e 403 quando usuário não tem cliente vinculado")
    void deveValidarErrosDeFavorito() throws Exception {
        String tokenA = obterToken("clientea.fav@locadora.uea.edu.br", "senha123");
        String tokenAdmin = obterToken("admin.fav@locadora.uea.edu.br", "senha123");

        mockMvc.perform(post("/api/favoritos/999999")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/favoritos/{veiculoCodigo}", veiculo2Codigo)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/favoritos")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }
}
