package br.edu.uea.locadora.controller;

import br.edu.uea.locadora.dto.CategoriaRequestDTO;
import br.edu.uea.locadora.dto.ClienteAtivoRequestDTO;
import br.edu.uea.locadora.dto.ClienteRequestDTO;
import br.edu.uea.locadora.dto.EnderecoDTO;
import br.edu.uea.locadora.dto.PagamentoRequestDTO;
import br.edu.uea.locadora.dto.ReservaRequestDTO;
import br.edu.uea.locadora.dto.VeiculoRequestDTO;
import br.edu.uea.locadora.model.enums.FormaPagamento;
import br.edu.uea.locadora.model.enums.StatusPagamento;
import br.edu.uea.locadora.model.enums.StatusVeiculo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("dev")
@Transactional
class ControllerIntegracaoTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    @DisplayName("Deve executar fluxo completo de Categoria com status HTTP, Header Location e PageResponse")
    void deveExecutarFluxoCategoria() throws Exception {
        // 1. POST: 201 Created com header Location
        CategoriaRequestDTO request = new CategoriaRequestDTO("Luxo Executivo", new BigDecimal("350.00"));
        String responseContent = mockMvc.perform(post("/api/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.codigo", notNullValue()))
                .andExpect(jsonPath("$.nome", is("Luxo Executivo")))
                .andExpect(jsonPath("$.valorDiaria", is(350.00)))
                .andReturn().getResponse().getContentAsString();

        JsonNode json = objectMapper.readTree(responseContent);
        long codigo = json.get("codigo").asLong();

        // 2. GET por código: 200 OK
        mockMvc.perform(get("/api/categorias/{codigo}", codigo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo", is((int) codigo)))
                .andExpect(jsonPath("$.nome", is("Luxo Executivo")));

        // 3. GET paginado com PageResponse
        mockMvc.perform(get("/api/categorias?page=0&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo", notNullValue()))
                .andExpect(jsonPath("$.numero", is(0)))
                .andExpect(jsonPath("$.tamanho", is(10)))
                .andExpect(jsonPath("$.totalElementos", notNullValue()))
                .andExpect(jsonPath("$.totalPaginas", notNullValue()));

        // 4. PUT: 200 OK
        CategoriaRequestDTO atualizacao = new CategoriaRequestDTO("Luxo Executivo Plus", new BigDecimal("380.00"));
        mockMvc.perform(put("/api/categorias/{codigo}", codigo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(atualizacao)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome", is("Luxo Executivo Plus")))
                .andExpect(jsonPath("$.valorDiaria", is(380.00)));

        // 5. DELETE: 204 No Content
        mockMvc.perform(delete("/api/categorias/{codigo}", codigo))
                .andExpect(status().isNoContent());

        // 6. GET após DELETE: 404 RFC 7807 ProblemDetail
        mockMvc.perform(get("/api/categorias/{codigo}", codigo))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title", is("Recurso Não Encontrado")))
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.detail", containsString("Categoria não encontrada")));
    }

    @Test
    @DisplayName("Deve validar Cliente com endereço embutido, busca filtrada, PATCH ativo e RFC 7807")
    void deveValidarFluxoCliente() throws Exception {
        EnderecoDTO endereco = new EnderecoDTO("Rua Recife", "500", "Apto 101", "Adrianópolis", "69057-002", "Manaus", "AM");
        ClienteRequestDTO request = new ClienteRequestDTO("Ana Paula", "33344455566", "(92) 99333-2211", true, endereco);

        // 1. POST: 201 Created
        String responseContent = mockMvc.perform(post("/api/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.codigo", notNullValue()))
                .andExpect(jsonPath("$.cnh", is("33344455566")))
                .andExpect(jsonPath("$.endereco.cidade", is("Manaus")))
                .andReturn().getResponse().getContentAsString();

        long codigoCliente = objectMapper.readTree(responseContent).get("codigo").asLong();

        // 2. GET com filtro de nome e CNH
        mockMvc.perform(get("/api/clientes?nome=Ana&cnh=333444"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo", hasSize(1)))
                .andExpect(jsonPath("$.conteudo[0].nome", is("Ana Paula")));

        // 3. PATCH /api/clientes/{codigo}/ativo com {"ativo": false}
        ClienteAtivoRequestDTO patchRequest = new ClienteAtivoRequestDTO(false);
        mockMvc.perform(patch("/api/clientes/{codigo}/ativo", codigoCliente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(patchRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo", is(false)));

        // 4. Validação Bean Validation (payload inválido): 400 Bad Request RFC 7807
        ClienteRequestDTO invalido = new ClienteRequestDTO("", "", "", true, null);
        mockMvc.perform(post("/api/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalido)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title", is("Erro de Validação")))
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.erros", notNullValue()));
    }

    @Test
    @DisplayName("Deve validar Veículo com filtros dinâmicos (categoriaCodigo, status, modelo) e paginação")
    void deveValidarFluxoVeiculo() throws Exception {
        // Criar categoria
        CategoriaRequestDTO catDto = new CategoriaRequestDTO("Econômico", new BigDecimal("120.00"));
        String catResponse = mockMvc.perform(post("/api/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(catDto)))
                .andReturn().getResponse().getContentAsString();
        long catCodigo = objectMapper.readTree(catResponse).get("codigo").asLong();

        // Criar veículo
        VeiculoRequestDTO veiculoDto = new VeiculoRequestDTO("XYZ9K99", "HB20 Sense", "Hyundai", 2024, StatusVeiculo.DISPONIVEL, catCodigo);
        mockMvc.perform(post("/api/veiculos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(veiculoDto)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.placa", is("XYZ9K99")));

        // GET com filtros combinados por AND
        mockMvc.perform(get("/api/veiculos?categoriaCodigo=" + catCodigo + "&status=DISPONIVEL&modelo=HB20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo", hasSize(1)))
                .andExpect(jsonPath("$.conteudo[0].modelo", is("HB20 Sense")))
                .andExpect(jsonPath("$.conteudo[0].categoria.nome", is("Econômico")));
    }

    @Test
    @DisplayName("Deve executar criação de reserva, validação de sobreposição (409), pagamento via /api/reservas/{codigo}/pagamentos e cancelamento")
    void deveExecutarFluxoReservaEPagamento() throws Exception {
        // 1. Criar Categoria
        CategoriaRequestDTO catDto = new CategoriaRequestDTO("Sedan", new BigDecimal("180.00"));
        String catRes = mockMvc.perform(post("/api/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(catDto)))
                .andReturn().getResponse().getContentAsString();
        long catId = objectMapper.readTree(catRes).get("codigo").asLong();

        // 2. Criar Veículo
        VeiculoRequestDTO vDto = new VeiculoRequestDTO("RES1A23", "Cronos Drive", "Fiat", 2024, StatusVeiculo.DISPONIVEL, catId);
        String vRes = mockMvc.perform(post("/api/veiculos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(vDto)))
                .andReturn().getResponse().getContentAsString();
        long vId = objectMapper.readTree(vRes).get("codigo").asLong();

        // 3. Criar Cliente Ativo
        EnderecoDTO endDto = new EnderecoDTO("Av. Brasil", "10", null, "Compensa", "69035-110", "Manaus", "AM");
        ClienteRequestDTO cDto = new ClienteRequestDTO("Bruno Costa", "88899900011", "(92) 98111-0000", true, endDto);
        String cRes = mockMvc.perform(post("/api/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cDto)))
                .andReturn().getResponse().getContentAsString();
        long cId = objectMapper.readTree(cRes).get("codigo").asLong();

        // 4. POST /api/reservas: 201 Created
        LocalDate hoje = LocalDate.now();
        ReservaRequestDTO rDto = new ReservaRequestDTO(cId, vId, hoje.plusDays(2), hoje.plusDays(5));
        String rRes = mockMvc.perform(post("/api/reservas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rDto)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status", is("PENDENTE")))
                .andExpect(jsonPath("$.valorTotal", is(540.00))) // 3 diárias * 180.00
                .andReturn().getResponse().getContentAsString();
        long rId = objectMapper.readTree(rRes).get("codigo").asLong();

        // 5. Filtro de Reservas combinados por AND
        mockMvc.perform(get("/api/reservas?clienteCodigo=" + cId + "&veiculoCodigo=" + vId + "&status=PENDENTE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo", hasSize(1)))
                .andExpect(jsonPath("$.conteudo[0].codigo", is((int) rId)));

        // 6. Tentativa de reserva conflitante para o mesmo veículo: 409 Conflict RFC 7807
        ReservaRequestDTO rConflito = new ReservaRequestDTO(cId, vId, hoje.plusDays(3), hoje.plusDays(4));
        mockMvc.perform(post("/api/reservas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rConflito)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title", is("Regra de Negócio Violada")))
                .andExpect(jsonPath("$.status", is(409)))
                .andExpect(jsonPath("$.detail", containsString("conflitante")));

        // 7. POST /api/reservas/{codigo}/pagamentos: 201 Created
        PagamentoRequestDTO pagDto = new PagamentoRequestDTO(rId, new BigDecimal("540.00"), FormaPagamento.PIX, StatusPagamento.APROVADO, "PIX-CONF-123");
        mockMvc.perform(post("/api/reservas/{codigo}/pagamentos", rId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(pagDto)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status", is("APROVADO")))
                .andExpect(jsonPath("$.valor", is(540.00)));

        // 8. PUT /api/reservas/{codigo}/cancelar com {"motivo": "string"}
        mockMvc.perform(put("/api/reservas/{codigo}/cancelar", rId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"Cancelamento pelo cliente devido a imprevisto\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CANCELADA")))
                .andExpect(jsonPath("$.motivoCancelamento", is("Cancelamento pelo cliente devido a imprevisto")));
    }
}
