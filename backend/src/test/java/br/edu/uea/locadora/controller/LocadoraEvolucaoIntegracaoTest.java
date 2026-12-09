package br.edu.uea.locadora.controller;

import br.edu.uea.locadora.dto.LoginRequestDTO;
import br.edu.uea.locadora.dto.PagamentoRequestDTO;
import br.edu.uea.locadora.dto.ReservaRequestDTO;
import br.edu.uea.locadora.dto.VeiculoRequestDTO;
import br.edu.uea.locadora.dto.VistoriaRequestDTO;
import br.edu.uea.locadora.model.Categoria;
import br.edu.uea.locadora.model.Cliente;
import br.edu.uea.locadora.model.Endereco;
import br.edu.uea.locadora.model.Permissao;
import br.edu.uea.locadora.model.Usuario;
import br.edu.uea.locadora.model.enums.FormaPagamento;
import br.edu.uea.locadora.model.enums.NivelCombustivel;
import br.edu.uea.locadora.model.enums.StatusPagamento;
import br.edu.uea.locadora.model.enums.StatusVeiculo;
import br.edu.uea.locadora.repository.AgenciaRepository;
import br.edu.uea.locadora.repository.CategoriaRepository;
import br.edu.uea.locadora.repository.ClienteRepository;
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
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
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
class LocadoraEvolucaoIntegracaoTest {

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
    private AgenciaRepository agenciaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private Clock clock;

    private MockMvc mockMvc;
    private Long clienteCodigo;
    private Long categoriaSuvCodigo;
    private Long agenciaCentroCodigo;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .build();

        Permissao roleAdmin = permissaoRepository.findByNome("ROLE_ADMIN")
                .orElseGet(() -> permissaoRepository.save(new Permissao("ROLE_ADMIN")));
        Permissao roleAtendente = permissaoRepository.findByNome("ROLE_ATENDENTE")
                .orElseGet(() -> permissaoRepository.save(new Permissao("ROLE_ATENDENTE")));
        Permissao roleCliente = permissaoRepository.findByNome("ROLE_CLIENTE")
                .orElseGet(() -> permissaoRepository.save(new Permissao("ROLE_CLIENTE")));

        if (!usuarioRepository.existsByEmail("admin.evo@locadora.uea.edu.br")) {
            usuarioRepository.save(new Usuario(
                    "Admin Evo",
                    "admin.evo@locadora.uea.edu.br",
                    passwordEncoder.encode("senha123"),
                    Set.of(roleAdmin)
            ));
        }

        if (!usuarioRepository.existsByEmail("atendente.evo@locadora.uea.edu.br")) {
            usuarioRepository.save(new Usuario(
                    "Atendente Evo",
                    "atendente.evo@locadora.uea.edu.br",
                    passwordEncoder.encode("senha123"),
                    Set.of(roleAtendente)
            ));
        }

        Cliente cliente = clienteRepository.save(Cliente.builder()
                .nome("Cliente Evo")
                .cnh("EVO10000001")
                .telefone("92991230001")
                .ativo(true)
                .endereco(new Endereco("Av. Brasil", "100", null, "Compensa", "69036110", "Manaus", "AM"))
                .build());
        this.clienteCodigo = cliente.getCodigo();

        if (!usuarioRepository.existsByEmail("cliente.evo@locadora.uea.edu.br")) {
            Usuario userCliente = new Usuario(
                    "Cliente Evo",
                    "cliente.evo@locadora.uea.edu.br",
                    passwordEncoder.encode("senha123"),
                    Set.of(roleCliente)
            );
            userCliente.setCliente(cliente);
            usuarioRepository.save(userCliente);
        }

        Categoria suv = categoriaRepository.save(new Categoria("SUV Teste", new BigDecimal("200.00")));
        this.categoriaSuvCodigo = suv.getCodigo();

        this.agenciaCentroCodigo = agenciaRepository.findByAtivaTrueOrderByCodigoAsc().stream()
                .filter(a -> a.getNome().contains("Centro"))
                .findFirst()
                .orElseThrow()
                .getCodigo();
    }

    private String obterToken(String email) throws Exception {
        LoginRequestDTO login = new LoginRequestDTO(email, "senha123");
        MvcResult result = mockMvc.perform(post("/api/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }

    @Test
    @DisplayName("Deve listar agências, criar veículo retrocompatível com ficha técnica padrão e validar horários + tolerância")
    void deveValidarAgenciasHorariosEFichaTecnicaRetrocompativel() throws Exception {
        String tokenAdmin = obterToken("admin.evo@locadora.uea.edu.br");
        String tokenCliente = obterToken("cliente.evo@locadora.uea.edu.br");

        mockMvc.perform(get("/api/agencias")
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))));

        // Criar veículo usando construtor antigo de 6 argumentos (retrocompatibilidade)
        VeiculoRequestDTO vDto = new VeiculoRequestDTO("EVO1A01", "Pulse Impetus", "Fiat", 2025, StatusVeiculo.DISPONIVEL, categoriaSuvCodigo);
        String vJson = mockMvc.perform(post("/api/veiculos")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(vDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.imagemUrl", is("/cars/suv-urbano.jpg")))
                .andExpect(jsonPath("$.cambio", is("AUTOMATICO")))
                .andExpect(jsonPath("$.lugares", is(5)))
                .andExpect(jsonPath("$.arCondicionado", is(true)))
                .andReturn().getResponse().getContentAsString();
        long veiculoCodigo = objectMapper.readTree(vJson).get("codigo").asLong();

        LocalDate hoje = LocalDate.now(clock);

        // Horário fora do expediente da agência Centro (08:00-20:00) -> 409 Conflict
        ReservaRequestDTO foraHorario = new ReservaRequestDTO(
                null, veiculoCodigo, hoje.plusDays(1), hoje.plusDays(3),
                LocalTime.of(5, 0), LocalTime.of(10, 0), agenciaCentroCodigo, agenciaCentroCodigo
        );
        mockMvc.perform(post("/api/reservas")
                        .header("Authorization", "Bearer " + tokenCliente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(foraHorario)))
                .andExpect(status().isConflict());

        // Reserva com devolução 9h após retirada (além da tolerância de 3h): 2 dias base + 1 diária extra = 3 * 200 = 600
        ReservaRequestDTO comHoraExtra = new ReservaRequestDTO(
                null, veiculoCodigo, hoje.plusDays(1), hoje.plusDays(3),
                LocalTime.of(9, 0), LocalTime.of(18, 0), agenciaCentroCodigo, agenciaCentroCodigo
        );
        mockMvc.perform(post("/api/reservas")
                        .header("Authorization", "Bearer " + tokenCliente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(comHoraExtra)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.valorTotal", is(600.00)))
                .andExpect(jsonPath("$.agenciaRetirada.codigo", is(agenciaCentroCodigo.intValue())))
                .andExpect(jsonPath("$.horaRetirada", is("09:00:00")))
                .andExpect(jsonPath("$.horaDevolucao", is("18:00:00")));
    }

    @Test
    @DisplayName("Deve registrar vistoria na retirada/devolução, validar km e exibir métricas financeiras para equipe")
    void deveValidarVistoriaEMetricasFinanceiras() throws Exception {
        String tokenAdmin = obterToken("admin.evo@locadora.uea.edu.br");
        String tokenAtendente = obterToken("atendente.evo@locadora.uea.edu.br");
        String tokenCliente = obterToken("cliente.evo@locadora.uea.edu.br");

        VeiculoRequestDTO vDto = new VeiculoRequestDTO("EVO2B02", "Corolla Altis", "Toyota", 2025, StatusVeiculo.DISPONIVEL, categoriaSuvCodigo);
        String vJson = mockMvc.perform(post("/api/veiculos")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(vDto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long veiculoCodigo = objectMapper.readTree(vJson).get("codigo").asLong();

        LocalDate hoje = LocalDate.now(clock);
        ReservaRequestDTO rDto = new ReservaRequestDTO(clienteCodigo, veiculoCodigo, hoje, hoje.plusDays(2));
        String rJson = mockMvc.perform(post("/api/reservas")
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rDto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long reservaCodigo = objectMapper.readTree(rJson).get("codigo").asLong();

        // Aprovar pagamento
        PagamentoRequestDTO pagDto = new PagamentoRequestDTO(
                reservaCodigo, new BigDecimal("400.00"), FormaPagamento.PIX, StatusPagamento.APROVADO, "PIX-EVO-01"
        );
        mockMvc.perform(post("/api/reservas/{codigo}/pagamentos", reservaCodigo)
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(pagDto)))
                .andExpect(status().isCreated());

        // Retirada com vistoria
        VistoriaRequestDTO vistoriaRetirada = new VistoriaRequestDTO(12500, NivelCombustivel.CHEIO, "Sem avarias.");
        mockMvc.perform(post("/api/reservas/{codigo}/retirada", reservaCodigo)
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(vistoriaRetirada)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("EM_ANDAMENTO")))
                .andExpect(jsonPath("$.vistoriaRetirada.quilometragem", is(12500)))
                .andExpect(jsonPath("$.vistoriaRetirada.nivelCombustivel", is("CHEIO")));

        // Devolução com km menor que a retirada -> 409 Conflict
        VistoriaRequestDTO vistoriaInvalida = new VistoriaRequestDTO(12400, NivelCombustivel.MEIO_TANQUE, "Erro leitura");
        mockMvc.perform(post("/api/reservas/{codigo}/devolucao", reservaCodigo)
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(vistoriaInvalida)))
                .andExpect(status().isConflict());

        // Devolução válida
        VistoriaRequestDTO vistoriaDevolucao = new VistoriaRequestDTO(12780, NivelCombustivel.TRES_QUARTOS, "Limpeza ok.");
        mockMvc.perform(post("/api/reservas/{codigo}/devolucao", reservaCodigo)
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(vistoriaDevolucao)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CONCLUIDA")))
                .andExpect(jsonPath("$.vistoriaDevolucao.quilometragem", is(12780)));

        // Métricas financeiras: 403 para CLIENTE, 200 para ATENDENTE
        mockMvc.perform(get("/api/dashboard/metricas")
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/dashboard/metricas")
                        .header("Authorization", "Bearer " + tokenAtendente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.faturamentoConfirmado", is(400.00)))
                .andExpect(jsonPath("$.pagamentosAprovados", is(1)))
                .andExpect(jsonPath("$.ticketMedio", is(400.00)))
                .andExpect(jsonPath("$.devolucoesEmAlerta", notNullValue()));
    }
}
