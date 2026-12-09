package br.edu.uea.locadora.controller;

import br.edu.uea.locadora.dto.LoginRequestDTO;
import br.edu.uea.locadora.dto.UsuarioAtualizacaoRequestDTO;
import br.edu.uea.locadora.dto.UsuarioRequestDTO;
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

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("dev")
@Transactional
class UsuarioControllerIntegracaoTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .build();
    }

    @Test
    @DisplayName("Deve permitir cadastro, atualização com senha opcional e bloquear senha curta e perfis não-admin")
    void deveGerenciarUsuariosComSenhaOpcionalERegrasDeAcesso() throws Exception {
        String adminToken = autenticar("admin@gmail.com", "admin123");
        String atendenteToken = autenticar("atendente@gmail.com", "atendente123");
        String clienteToken = autenticar("cliente@gmail.com", "cliente123");

        // Não autenticado -> 401
        mockMvc.perform(get("/api/usuarios"))
                .andExpect(status().isUnauthorized());

        // Atendente e Cliente -> 403
        mockMvc.perform(get("/api/usuarios")
                        .header("Authorization", "Bearer " + atendenteToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/usuarios")
                        .header("Authorization", "Bearer " + clienteToken))
                .andExpect(status().isForbidden());

        // Admin cria usuário
        UsuarioRequestDTO criarDto = new UsuarioRequestDTO(
                "Operador Novo",
                "operador.novo@locadora.uea.edu.br",
                "senha123",
                List.of("ROLE_ATENDENTE")
        );

        MvcResult createdRes = mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(criarDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome", is("Operador Novo")))
                .andExpect(jsonPath("$.permissoes[0]", is("ROLE_ATENDENTE")))
                .andReturn();

        Long codigo = objectMapper.readTree(createdRes.getResponse().getContentAsString()).get("codigo").asLong();

        // Atualizar mantendo senha em branco -> 200 e senha antiga continua funcionando
        UsuarioAtualizacaoRequestDTO atualizarSemSenha = new UsuarioAtualizacaoRequestDTO(
                "Operador Editado",
                "operador.novo@locadora.uea.edu.br",
                "",
                List.of("ROLE_ADMIN")
        );

        mockMvc.perform(put("/api/usuarios/{codigo}", codigo)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(atualizarSemSenha)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome", is("Operador Editado")))
                .andExpect(jsonPath("$.permissoes[0]", is("ROLE_ADMIN")));

        // Login com senha original preservada
        autenticar("operador.novo@locadora.uea.edu.br", "senha123");

        // Atualizar com senha menor que 6 caracteres -> 400 ProblemDetail
        UsuarioAtualizacaoRequestDTO atualizarSenhaCurta = new UsuarioAtualizacaoRequestDTO(
                "Operador Editado",
                "operador.novo@locadora.uea.edu.br",
                "123",
                List.of("ROLE_ADMIN")
        );

        mockMvc.perform(put("/api/usuarios/{codigo}", codigo)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(atualizarSenhaCurta)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.senha", containsString("6")));

        // Excluir usuário criado
        mockMvc.perform(delete("/api/usuarios/{codigo}", codigo)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    private String autenticar(String email, String senha) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequestDTO(email, senha))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }
}
