package br.edu.uea.locadora.controller;

import br.edu.uea.locadora.dto.CadastroClienteRequestDTO;
import br.edu.uea.locadora.dto.EnderecoDTO;
import br.edu.uea.locadora.dto.ReservaRequestDTO;
import br.edu.uea.locadora.model.Categoria;
import br.edu.uea.locadora.model.Veiculo;
import br.edu.uea.locadora.model.enums.StatusVeiculo;
import br.edu.uea.locadora.repository.CategoriaRepository;
import br.edu.uea.locadora.repository.VeiculoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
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
class CadastroClienteIntegracaoTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private VeiculoRepository veiculoRepository;

    private MockMvc mockMvc;
    private Long veiculoCodigo;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .build();

        Categoria cat = categoriaRepository.save(new Categoria("AutoCadastro Teste", new BigDecimal("180.00")));
        Veiculo vei = veiculoRepository.save(Veiculo.builder()
                .placa("REG1A23")
                .modelo("HB20")
                .marca("Hyundai")
                .ano(2026)
                .status(StatusVeiculo.DISPONIVEL)
                .categoria(cat)
                .build());
        this.veiculoCodigo = vei.getCodigo();
    }

    @Test
    @DisplayName("Deve permitir auto-cadastro público com ROLE_CLIENTE, bloquear duplicidades 409 e impedir acesso administrativo 403")
    void deveRegistrarNovoClienteComEscopoRestrito() throws Exception {
        CadastroClienteRequestDTO novoCliente = new CadastroClienteRequestDTO(
                "Mariana AutoCadastro",
                "mariana.auto@locadora.uea.edu.br",
                "senha123",
                "88899900011",
                "(92) 99333-4455",
                new EnderecoDTO("Rua Nova", "45", "Casa", "Centro", "69010-020", "Manaus", "AM")
        );

        MvcResult result = mockMvc.perform(post("/api/auth/registrar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(novoCliente)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andExpect(jsonPath("$.clienteCodigo", notNullValue()))
                .andExpect(jsonPath("$.roles", hasItem("ROLE_CLIENTE")))
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        String token = json.get("accessToken").asText();
        long clienteCodigo = json.get("clienteCodigo").asLong();

        // Consegue consultar veículos e criar reserva para si mesmo
        mockMvc.perform(get("/api/veiculos")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        ReservaRequestDTO reserva = new ReservaRequestDTO(
                null,
                veiculoCodigo,
                LocalDate.now().plusDays(1),
                LocalDate.now().plusDays(3)
        );
        mockMvc.perform(post("/api/reservas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reserva)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cliente.codigo", is((int) clienteCodigo)))
                .andExpect(jsonPath("$.status", is("PENDENTE")));

        // Bloqueado em endpoints administrativos/operacionais
        mockMvc.perform(get("/api/usuarios")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/clientes")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        // E-mail duplicado -> 409
        CadastroClienteRequestDTO emailDup = new CadastroClienteRequestDTO(
                "Outra Pessoa",
                "mariana.auto@locadora.uea.edu.br",
                "senha123",
                "77766655544",
                "(92) 99444-5566",
                new EnderecoDTO("Rua B", "10", null, "Centro", "69010-000", "Manaus", "AM")
        );
        mockMvc.perform(post("/api/auth/registrar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(emailDup)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("e-mail")));

        // CNH duplicada -> 409
        CadastroClienteRequestDTO cnhDup = new CadastroClienteRequestDTO(
                "Outra Pessoa",
                "outra.pessoa@locadora.uea.edu.br",
                "senha123",
                "88899900011",
                "(92) 99444-5566",
                new EnderecoDTO("Rua B", "10", null, "Centro", "69010-000", "Manaus", "AM")
        );
        mockMvc.perform(post("/api/auth/registrar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cnhDup)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("CNH")));

        // Senha curta -> 400
        CadastroClienteRequestDTO senhaCurta = new CadastroClienteRequestDTO(
                "Invalido",
                "invalido@locadora.uea.edu.br",
                "123",
                "11100099988",
                "(92) 99000-0000",
                new EnderecoDTO("Rua C", "1", null, "Centro", "69010-000", "Manaus", "AM")
        );
        mockMvc.perform(post("/api/auth/registrar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(senhaCurta)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.senha", notNullValue()));
    }
}
