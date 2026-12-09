package br.edu.uea.locadora.controller;

import br.edu.uea.locadora.dto.LoginRequestDTO;
import br.edu.uea.locadora.model.Categoria;
import br.edu.uea.locadora.model.Cliente;
import br.edu.uea.locadora.model.Endereco;
import br.edu.uea.locadora.model.Permissao;
import br.edu.uea.locadora.model.Reserva;
import br.edu.uea.locadora.model.Usuario;
import br.edu.uea.locadora.model.Veiculo;
import br.edu.uea.locadora.model.enums.StatusReserva;
import br.edu.uea.locadora.model.enums.StatusVeiculo;
import br.edu.uea.locadora.repository.CategoriaRepository;
import br.edu.uea.locadora.repository.ClienteRepository;
import br.edu.uea.locadora.repository.PermissaoRepository;
import br.edu.uea.locadora.repository.ReservaRepository;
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
import java.time.Clock;
import java.time.LocalDate;
import java.util.Set;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("dev")
@Transactional
class VeiculoDisponibilidadeIntegracaoTest {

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
    private ReservaRepository reservaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private Clock clock;

    private MockMvc mockMvc;
    private Long categoriaCodigo;
    private Long veiculoOcupadoCodigo;
    private Long veiculoLivreComCanceladaCodigo;
    private LocalDate hoje;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .build();

        this.hoje = LocalDate.now(clock);

        Permissao roleCliente = permissaoRepository.findByNome("ROLE_CLIENTE")
                .orElseGet(() -> permissaoRepository.save(new Permissao("ROLE_CLIENTE")));

        Cliente cliente = clienteRepository.save(Cliente.builder()
                .nome("Cliente Disponibilidade")
                .cnh("DSP10000001")
                .telefone("92991112233")
                .ativo(true)
                .endereco(new Endereco("Rua D", "10", null, "Centro", "69000003", "Manaus", "AM"))
                .build());

        if (!usuarioRepository.existsByEmail("cliente.disp@locadora.uea.edu.br")) {
            Usuario user = new Usuario(
                    "Cliente Disponibilidade",
                    "cliente.disp@locadora.uea.edu.br",
                    passwordEncoder.encode("senha123"),
                    Set.of(roleCliente)
            );
            user.setCliente(cliente);
            usuarioRepository.save(user);
        }

        Categoria cat = categoriaRepository.save(new Categoria("Categoria Disponibilidade", new BigDecimal("180.00")));
        this.categoriaCodigo = cat.getCodigo();

        Veiculo vOcupado = veiculoRepository.save(Veiculo.builder()
                .placa("DSP1A01")
                .marca("Toyota")
                .modelo("Yaris Sedan")
                .ano(2025)
                .status(StatusVeiculo.DISPONIVEL)
                .categoria(cat)
                .build());

        Veiculo vCancelado = veiculoRepository.save(Veiculo.builder()
                .placa("DSP2B02")
                .marca("Honda")
                .modelo("City Touring")
                .ano(2025)
                .status(StatusVeiculo.DISPONIVEL)
                .categoria(cat)
                .build());

        this.veiculoOcupadoCodigo = vOcupado.getCodigo();
        this.veiculoLivreComCanceladaCodigo = vCancelado.getCodigo();

        // Reserva PENDENTE de hoje+2 até hoje+5 no veículo ocupado
        reservaRepository.save(Reserva.builder()
                .dataReserva(hoje)
                .dataRetirada(hoje.plusDays(2))
                .dataDevolucao(hoje.plusDays(5))
                .valorTotal(new BigDecimal("540.00"))
                .status(StatusReserva.PENDENTE)
                .cliente(cliente)
                .veiculo(vOcupado)
                .build());

        // Reserva CANCELADA no mesmo período para o segundo veículo (não deve bloquear)
        reservaRepository.save(Reserva.builder()
                .dataReserva(hoje)
                .dataRetirada(hoje.plusDays(2))
                .dataDevolucao(hoje.plusDays(5))
                .valorTotal(new BigDecimal("540.00"))
                .status(StatusReserva.CANCELADA)
                .motivoCancelamento("Teste de cancelamento")
                .cliente(cliente)
                .veiculo(vCancelado)
                .build());
    }

    private String obterTokenCliente() throws Exception {
        LoginRequestDTO login = new LoginRequestDTO("cliente.disp@locadora.uea.edu.br", "senha123");
        MvcResult result = mockMvc.perform(post("/api/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode jsonNode = objectMapper.readTree(result.getResponse().getContentAsString());
        return jsonNode.get("accessToken").asText();
    }

    @Test
    @DisplayName("Deve ocultar veículo com reserva ativa conflitante e manter veículo livre ou com reserva cancelada")
    void deveFiltrarPorDisponibilidadeNoPeriodo() throws Exception {
        String token = obterTokenCliente();

        // Conflito em [hoje+3, hoje+6]: só o veículo com reserva CANCELADA aparece
        mockMvc.perform(get("/api/veiculos")
                        .param("categoriaCodigo", categoriaCodigo.toString())
                        .param("status", "DISPONIVEL")
                        .param("dataRetirada", hoje.plusDays(3).toString())
                        .param("dataDevolucao", hoje.plusDays(6).toString())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo", hasSize(1)))
                .andExpect(jsonPath("$.conteudo[0].codigo", org.hamcrest.Matchers.is(veiculoLivreComCanceladaCodigo.intValue())));

        // Retirada exatamente no dia de devolução [hoje+5, hoje+7]: ambos livres
        mockMvc.perform(get("/api/veiculos")
                        .param("categoriaCodigo", categoriaCodigo.toString())
                        .param("status", "DISPONIVEL")
                        .param("dataRetirada", hoje.plusDays(5).toString())
                        .param("dataDevolucao", hoje.plusDays(7).toString())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo", hasSize(2)));

        // Combinando com apenasFavoritos=true
        mockMvc.perform(post("/api/favoritos/{codigo}", veiculoOcupadoCodigo)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/veiculos")
                        .param("apenasFavoritos", "true")
                        .param("dataRetirada", hoje.plusDays(5).toString())
                        .param("dataDevolucao", hoje.plusDays(7).toString())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo[*].codigo", contains(veiculoOcupadoCodigo.intValue())));
    }

    @Test
    @DisplayName("Deve retornar 400 Bad Request para períodos incompletos, retroativos ou invertidos")
    void deveRejeitarPeriodoInvalido() throws Exception {
        String token = obterTokenCliente();

        // Só dataRetirada
        mockMvc.perform(get("/api/veiculos")
                        .param("dataRetirada", hoje.plusDays(1).toString())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        // Data retroativa
        mockMvc.perform(get("/api/veiculos")
                        .param("dataRetirada", hoje.minusDays(1).toString())
                        .param("dataDevolucao", hoje.plusDays(2).toString())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        // Retirada >= devolução
        mockMvc.perform(get("/api/veiculos")
                        .param("dataRetirada", hoje.plusDays(3).toString())
                        .param("dataDevolucao", hoje.plusDays(3).toString())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }
}
