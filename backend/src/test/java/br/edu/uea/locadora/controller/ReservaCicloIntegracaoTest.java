package br.edu.uea.locadora.controller;

import br.edu.uea.locadora.dto.LoginRequestDTO;
import br.edu.uea.locadora.dto.PagamentoRequestDTO;
import br.edu.uea.locadora.dto.ReservaRequestDTO;
import br.edu.uea.locadora.model.Categoria;
import br.edu.uea.locadora.model.Cliente;
import br.edu.uea.locadora.model.Endereco;
import br.edu.uea.locadora.model.Permissao;
import br.edu.uea.locadora.model.Usuario;
import br.edu.uea.locadora.model.Veiculo;
import br.edu.uea.locadora.model.enums.FormaPagamento;
import br.edu.uea.locadora.model.enums.StatusPagamento;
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
import java.time.LocalDate;
import java.util.Set;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("dev")
@Transactional
class ReservaCicloIntegracaoTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private VeiculoRepository veiculoRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PermissaoRepository permissaoRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;
    private Long veiculoDisponivelCodigo;
    private Long outroClienteCodigo;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .build();

        Categoria categoria = categoriaRepository.save(new Categoria("Ciclo Teste", new BigDecimal("200.00")));
        Veiculo veiculo = veiculoRepository.save(Veiculo.builder()
                .placa("CIC1A23")
                .modelo("Pulse")
                .marca("Fiat")
                .ano(2026)
                .status(StatusVeiculo.DISPONIVEL)
                .categoria(categoria)
                .build());
        this.veiculoDisponivelCodigo = veiculo.getCodigo();

        Cliente outroCliente = clienteRepository.save(Cliente.builder()
                .nome("Outro Cliente Ciclo")
                .cnh("77766655544")
                .telefone("(92) 98888-1122")
                .ativo(true)
                .endereco(Endereco.builder()
                        .logradouro("Rua A")
                        .numero("10")
                        .bairro("Centro")
                        .cep("69000-000")
                        .cidade("Manaus")
                        .estado("AM")
                        .build())
                .build());
        this.outroClienteCodigo = outroCliente.getCodigo();

        Permissao roleAtendente = permissaoRepository.findByNome("ROLE_ATENDENTE")
                .orElseGet(() -> permissaoRepository.save(new Permissao("ROLE_ATENDENTE")));
        if (!usuarioRepository.existsByEmail("atendente.ciclo@locadora.uea.edu.br")) {
            usuarioRepository.save(new Usuario(
                    "Atendente Ciclo",
                    "atendente.ciclo@locadora.uea.edu.br",
                    passwordEncoder.encode("senha123"),
                    Set.of(roleAtendente)
            ));
        }
    }

    private JsonNode autenticar(String email, String senha) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequestDTO(email, senha))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    @Test
    @DisplayName("Deve executar ciclo completo: Cliente cria e paga -> Atendente retira e devolve, bloqueando terceiros")
    void deveExecutarCicloCompletoComEscopoCliente() throws Exception {
        JsonNode loginCliente = autenticar("cliente@gmail.com", "cliente123");
        String tokenCliente = loginCliente.get("accessToken").asText();
        long clienteProprioCodigo = loginCliente.get("clienteCodigo").asLong();

        String tokenAtendente = autenticar("atendente.ciclo@locadora.uea.edu.br", "senha123")
                .get("accessToken").asText();

        LocalDate hoje = LocalDate.now();

        // 1. Cliente cria reserva para si mesmo (2 dias = 400.00)
        ReservaRequestDTO novaReserva = new ReservaRequestDTO(
                null,
                veiculoDisponivelCodigo,
                hoje.plusDays(1),
                hoje.plusDays(3)
        );
        String reservaBody = mockMvc.perform(post("/api/reservas")
                        .header("Authorization", "Bearer " + tokenCliente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(novaReserva)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("PENDENTE")))
                .andExpect(jsonPath("$.cliente.codigo", is((int) clienteProprioCodigo)))
                .andExpect(jsonPath("$.valorTotal", is(400.00)))
                .andReturn().getResponse().getContentAsString();

        long reservaCodigo = objectMapper.readTree(reservaBody).get("codigo").asLong();

        // 2. Cliente tentando criar reserva em nome de outro cliente -> 403
        ReservaRequestDTO paraTerceiro = new ReservaRequestDTO(
                outroClienteCodigo,
                veiculoDisponivelCodigo,
                hoje.plusDays(5),
                hoje.plusDays(7)
        );
        mockMvc.perform(post("/api/reservas")
                        .header("Authorization", "Bearer " + tokenCliente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(paraTerceiro)))
                .andExpect(status().isForbidden());

        // 3. Cliente registra pagamento RECUSADO -> reserva permanece PENDENTE
        PagamentoRequestDTO recusado = new PagamentoRequestDTO(
                reservaCodigo,
                new BigDecimal("400.00"),
                FormaPagamento.CARTAO_CREDITO,
                StatusPagamento.RECUSADO,
                "TX-REC-001"
        );
        mockMvc.perform(post("/api/reservas/{codigo}/pagamentos", reservaCodigo)
                        .header("Authorization", "Bearer " + tokenCliente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(recusado)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("RECUSADO")));

        mockMvc.perform(get("/api/reservas/{codigo}", reservaCodigo)
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("PENDENTE")));

        // 4. Cliente registra pagamento APROVADO -> reserva vira RESERVADA
        PagamentoRequestDTO aprovado = new PagamentoRequestDTO(
                reservaCodigo,
                new BigDecimal("400.00"),
                FormaPagamento.PIX,
                StatusPagamento.APROVADO,
                "TX-APR-002"
        );
        mockMvc.perform(post("/api/reservas/{codigo}/pagamentos", reservaCodigo)
                        .header("Authorization", "Bearer " + tokenCliente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(aprovado)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("APROVADO")));

        // 5. Cliente NÃO pode confirmar retirada nem devolução -> 403
        mockMvc.perform(post("/api/reservas/{codigo}/retirada", reservaCodigo)
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isForbidden());

        // 6. Atendente confirma retirada -> EM_ANDAMENTO
        mockMvc.perform(post("/api/reservas/{codigo}/retirada", reservaCodigo)
                        .header("Authorization", "Bearer " + tokenAtendente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("EM_ANDAMENTO")))
                .andExpect(jsonPath("$.veiculo.categoriaNome", is("Ciclo Teste")));

        // 7. Atendente registra devolução -> CONCLUIDA
        mockMvc.perform(post("/api/reservas/{codigo}/devolucao", reservaCodigo)
                        .header("Authorization", "Bearer " + tokenAtendente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CONCLUIDA")));

        // 8. Cancelamento de reserva CONCLUIDA é rejeitado -> 409
        mockMvc.perform(put("/api/reservas/{codigo}/cancelar", reservaCodigo)
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Tentativa inválida\"}"))
                .andExpect(status().isConflict());

        // 9. Atendente cria reserva para outro cliente; Cliente não consegue listar nem ver detalhe dela (403)
        ReservaRequestDTO reservaOutro = new ReservaRequestDTO(
                outroClienteCodigo,
                veiculoDisponivelCodigo,
                hoje.plusDays(10),
                hoje.plusDays(12)
        );
        String outroBody = mockMvc.perform(post("/api/reservas")
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reservaOutro)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long outroReservaCodigo = objectMapper.readTree(outroBody).get("codigo").asLong();

        mockMvc.perform(get("/api/reservas/{codigo}", outroReservaCodigo)
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/reservas")
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo", hasSize(1)))
                .andExpect(jsonPath("$.conteudo[0].codigo", is((int) reservaCodigo)))
                .andExpect(jsonPath("$.conteudo[0].cliente.codigo", is((int) clienteProprioCodigo)));

        mockMvc.perform(get("/api/pagamentos/reserva/{codigo}", reservaCodigo)
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].codigoTransacao", notNullValue()));
    }
}
