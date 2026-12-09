# Implementation Plan: Vehicle Rental API (Locadora API)

**Branch**: `001-vehicle-rental-api` | **Date**: 2026-11-29 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/001-vehicle-rental-api/spec.md`

---

## Summary

Construção de uma API didática e profissional para locação de veículos conforme o diagrama de modelo conceitual (`docs/model-diagram.jpg`), estruturada estritamente em camadas (`model`, `repository`, `service`, `dto`, `controller`, `security`). A arquitetura adota Java 21, Spring Boot, Spring Data JPA com Specifications para consultas dinâmicas paginadas, Spring Security com OAuth2 Resource Server/JOSE para emissão e validação de tokens JWT, documentação interativa via springdoc-openapi, perfil de desenvolvimento com H2 e dados fictícios em memória, e perfil de produção com PostgreSQL, Flyway e Docker Compose, utilizando exclusivamente arquivos `.properties` para configuração.

---

## Technical Context

- **Language/Version**: Java 21 LTS
- **Primary Dependencies**:
  - Spring Boot (Web MVC, Data JPA, Validation, Security)
  - `spring-boot-starter-oauth2-resource-server` & Nimbus JOSE JWT
  - `springdoc-openapi-starter-webmvc-ui` (versão 3.2.0 / 2.8+ compatível)
  - Project Lombok (uso seletivo: `@Getter`, `@Setter`, `@NoArgsConstructor`, `@RequiredArgsConstructor`)
  - Flyway Migration (`flyway-core`, `flyway-database-postgresql`)
- **Storage**:
  - Dev: H2 Database em memória (`jdbc:h2:mem:locadoradb`)
  - Prod: PostgreSQL 16+ via Docker Compose (`jdbc:postgresql://postgres:5432/locadora_db`)
- **Testing**: JUnit 5, Mockito, AssertJ, Spring Boot Test (`MockMvc`)
- **Target Platform**: JVM 21, Linux / Windows / Docker Container
- **Project Type**: RESTful Web Service em camadas didáticas
- **Performance Goals**:
  - Consultas filtradas e paginadas respondendo em $< 1$s
  - Prevenção 100% consistente de sobreposição temporal de reservas concorrentes
- **Constraints**:
  - Injeção obrigatória por construtor com campos `private final` (sem `@Autowired` em campos privados)
  - Lombok seletivo: estritamente proibido `@Data` em entidades JPA
  - Controllers comunicam-se exclusivamente com DTOs (Java records) e services (sem acesso direto a repositories)
  - Configurações do Spring realizadas exclusivamente através de arquivos `.properties` (proibido YAML)
  - Execução e entrega faseada (fases 1 a 6)
- **Scale/Scope**:
  - 8 entidades de domínio e segurança (`Categoria`, `Veiculo`, `Cliente`, `Endereco` embedded, `Reserva`, `Pagamento`, `Usuario`, `Permissao`)
  - 4 enumerações mapeadas como STRING
  - 6 controladores REST principais

---

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Princípio Constitucional | Status | Avaliação / Evidência no Plano |
|---|---|---|
| **I. Didactic Layered Architecture & Strict Boundaries** | **PASS** | Camadas estritas `model`, `repository`, `service`, `dto`, `controller`, `security`. Regras no `service`; controllers sem acesso direto a repositórios. |
| **II. DTO-Driven API Boundaries & Input Validation** | **PASS** | Todos os endpoints recebem e retornam Java `record`s (DTOs) com Bean Validation. Entidades JPA não vazam para a API. |
| **III. Explicit Constructor-Based Dependency Injection** | **PASS** | Todos os componentes usam `private final` com construtores explícitos ou `@RequiredArgsConstructor`. Proibido `@Autowired` em campos. |
| **IV. Selective and Safe Lombok Usage** | **PASS** | Proibido `@Data` nas entidades. Uso de `@Getter`, `@Setter`, `@NoArgsConstructor(access = PROTECTED)` e `equals`/`hashCode` seguros. |
| **V. Exclusive Properties-Based Spring Configuration** | **PASS** | Apenas `application.properties`, `application-dev.properties` e `application-prod.properties`. Proibido arquivos `.yml`/`.yaml`. |
| **Infrastructure & Containerization Standards** | **PASS** | `docker-compose.yml` orquestra PostgreSQL e aplicação com variáveis sincronizadas com `.properties`. |
| **Phased Development & Delivery Gate** | **PASS** | Roadmap estruturado exatamente em 6 fases independentes e testáveis; parada após planejamento sem implementar antecipadamente. |

---

## Project Structure

### Documentation (this feature)

```text
specs/001-vehicle-rental-api/
├── plan.md              # Este arquivo (Plano de implementação)
├── research.md          # Fase 0 (Decisões arquiteturais e técnicas)
├── data-model.md        # Fase 1 (Entidades, enums e relacionamentos)
├── quickstart.md        # Fase 1 (Guia de validação e roteiro E2E)
├── checklists/
│   └── requirements.md  # Checklist de qualidade da especificação
└── contracts/           # Fase 1 (Contratos de endpoints REST)
    ├── auth.md
    ├── categorias.md
    ├── veiculos.md
    ├── clientes.md
    ├── reservas.md
    └── pagamentos.md
```

### Source Code (repository root)

```text
locadora-api/
├── pom.xml
├── mvnw
├── mvnw.cmd
├── .mvn/wrapper/
│   ├── maven-wrapper.jar
│   └── maven-wrapper.properties
├── docker-compose.yml
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── br/edu/uea/locadora/
│   │   │       ├── LocadoraApiApplication.java
│   │   │       ├── model/
│   │   │       │   ├── Categoria.java
│   │   │       │   ├── Veiculo.java
│   │   │       │   ├── Cliente.java
│   │   │       │   ├── Endereco.java
│   │   │       │   ├── Reserva.java
│   │   │       │   ├── Pagamento.java
│   │   │       │   ├── Usuario.java
│   │   │       │   ├── Permissao.java
│   │   │       │   └── enums/
│   │   │       │       ├── StatusVeiculo.java
│   │   │       │       ├── StatusReserva.java
│   │   │       │       ├── StatusPagamento.java
│   │   │       │       └── FormaPagamento.java
│   │   │       ├── repository/
│   │   │       │   ├── CategoriaRepository.java
│   │   │       │   ├── VeiculoRepository.java
│   │   │       │   ├── ClienteRepository.java
│   │   │       │   ├── ReservaRepository.java
│   │   │       │   ├── PagamentoRepository.java
│   │   │       │   ├── UsuarioRepository.java
│   │   │       │   ├── PermissaoRepository.java
│   │   │       │   └── spec/
│   │   │       │       ├── VeiculoSpecification.java
│   │   │       │       ├── ReservaSpecification.java
│   │   │       │       └── ClienteSpecification.java
│   │   │       ├── service/
│   │   │       │   ├── CategoriaService.java
│   │   │       │   ├── VeiculoService.java
│   │   │       │   ├── ClienteService.java
│   │   │       │   ├── ReservaService.java
│   │   │       │   ├── PagamentoService.java
│   │   │       │   ├── UsuarioService.java
│   │   │       │   └── exception/
│   │   │       │       ├── RegraDeNegocioException.java
│   │   │       │       └── RecursoNaoEncontradoException.java
│   │   │       ├── dto/
│   │   │       │   ├── request/
│   │   │       │   │   ├── CategoriaRequestDTO.java
│   │   │       │   │   ├── VeiculoRequestDTO.java
│   │   │       │   │   ├── ClienteRequestDTO.java
│   │   │       │   │   ├── EnderecoRequestDTO.java
│   │   │       │   │   ├── ReservaRequestDTO.java
│   │   │       │   │   ├── CancelamentoReservaDTO.java
│   │   │       │   │   ├── PagamentoRequestDTO.java
│   │   │       │   │   └── LoginRequestDTO.java
│   │   │       │   └── response/
│   │   │       │       ├── CategoriaResponseDTO.java
│   │   │       │       ├── VeiculoResponseDTO.java
│   │   │       │       ├── ClienteResponseDTO.java
│   │   │       │       ├── EnderecoResponseDTO.java
│   │   │       │       ├── ReservaResponseDTO.java
│   │   │       │       ├── PagamentoResponseDTO.java
│   │   │       │       ├── TokenResponseDTO.java
│   │   │       │       └── ApiErrorResponse.java
│   │   │       ├── controller/
│   │   │       │   ├── CategoriaController.java
│   │   │       │   ├── VeiculoController.java
│   │   │       │   ├── ClienteController.java
│   │   │       │   ├── ReservaController.java
│   │   │       │   ├── PagamentoController.java
│   │   │       │   ├── AuthController.java
│   │   │       │   └── exception/
│   │   │       │       └── GlobalExceptionHandler.java
│   │   │       └── security/
│   │   │           ├── SecurityConfig.java
│   │   │           ├── JwtService.java
│   │   │           └── UserDetailsServiceImpl.java
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── application-dev.properties
│   │       ├── application-prod.properties
│   │       ├── data.sql
│   │       └── db/migration/
│   │           └── V1__initial_schema.sql
│   └── test/
│       └── java/
│           └── br/edu/uea/locadora/
│               ├── service/
│               │   ├── ReservaServiceTest.java
│               │   └── PagamentoServiceTest.java
│               └── controller/
│                   ├── CategoriaControllerTest.java
│                   └── ReservaControllerTest.java
```

**Structure Decision**: Monolito modular em camadas didáticas Spring Boot padrão Maven com pacote raiz `br.edu.uea.locadora`, garantindo desacoplamento claro e cumprimento integral da Constituição.

---

## Roadmap de Execução em 6 Fases

### Fase 1: Domínio e Repositories
- Inicialização do projeto Spring Boot com `pom.xml`, Maven Wrapper e pacote base `br.edu.uea.locadora`.
- Criação das entidades JPA com Lombok seletivo: `Categoria`, `Veiculo`, `Cliente` com `@Embedded Endereco`, `Reserva` (ManyToOne LAZY sem cascade remove), `Pagamento` (ManyToOne LAZY), `Usuario` e `Permissao` (ManyToMany).
- Enumerações com `@Enumerated(EnumType.STRING)`: `StatusVeiculo`, `StatusReserva`, `StatusPagamento`, `FormaPagamento`.
- Criação das interfaces de repositório Spring Data JPA (`JpaRepository` e `JpaSpecificationExecutor`).
- Implementação de `Specification` para filtros dinâmicos: `VeiculoSpecification`, `ReservaSpecification`, `ClienteSpecification`.

### Fase 2: Serviços e Regras de Negócio
- Implementação dos serviços transacionais com injeção por construtor: `CategoriaService`, `VeiculoService`, `ClienteService`, `ReservaService`, `PagamentoService`, `UsuarioService`.
- Regras de validação de clientes: bloqueio de clientes inativos para novas reservas; verificação de CNH e placa únicas.
- Regras de reserva: validação de datas (`dataRetirada >= hoje` e `dataRetirada < dataDevolucao`), cálculo automático de diárias e valor total, inicialização em `PENDENTE`.
- Verificação de sobreposição de reservas para o mesmo veículo (`RESERVADA`, `EM_ANDAMENTO`).
- Regras de pagamento: validação de valor positivo, vínculo a reserva pendente, transição para `RESERVADA` e veículo para `RESERVADO` se `APROVADO`.
- Ciclo de vida: retirada (`EM_ANDAMENTO`/`EM_USO`), devolução (`CONCLUIDA`/`DISPONIVEL`), cancelamento restrito a `PENDENTE`/`RESERVADA` com justificativa obrigatória.

### Fase 3: DTOs, Controllers e Filtros com Paginação e Tratamento de Exceções
- Criação de DTOs baseados em Java `record`s com Bean Validation (`@NotNull`, `@NotBlank`, `@DecimalMin`, etc.).
- Implementação dos controladores REST: `CategoriaController`, `VeiculoController`, `ClienteController`, `ReservaController`, `PagamentoController`.
- Configuração de paginação padrão (página 0, tamanho 20, máximo 100, desempate por `codigo`).
- Implementação do `@RestControllerAdvice` (`GlobalExceptionHandler`) mapeando:
  - 400 Bad Request: Validações e argumentos inválidos.
  - 404 Not Found: Recursos não encontrados (`RecursoNaoEncontradoException`).
  - 409 Conflict: Violações de regras de negócio, unicidade e sobreposição (`RegraDeNegocioException`).

### Fase 4: Segurança e JWT
- Configuração do Spring Security com `SecurityFilterChain` e autenticação stateless.
- Integração com OAuth2 Resource Server / JOSE / Nimbus JWT para codificação e decodificação de tokens JWT.
- Implementação de `AuthController` (`POST /api/auth/login`) gerando token para `Usuario` com roles.
- Proteção de endpoints e autorização granular por perfis (`Admin`, `Atendente`, `Cliente`).

### Fase 5: Swagger OpenAPI e Coleção Insomnia
- Adição da dependência `springdoc-openapi-starter-webmvc-ui` 3.2.0.
- Configuração do `OpenAPI` bean com metadados didáticos da API, esquema de segurança Bearer JWT e descrição das tags.
- Geração de arquivo de exportação de coleção Insomnia/Postman para importação direta e testes de todos os endpoints.

### Fase 6: Docker Compose e Perfil de Produção
- Configuração de `application.properties` com profile dev ativo por padrão.
- Criação de `application-dev.properties` (H2 em memória e `data.sql` com massa fictícia).
- Criação de `application-prod.properties` (PostgreSQL, Flyway migrations e `ddl-auto=validate`).
- Script de migração Flyway inicial `V1__initial_schema.sql`.
- Criação de `docker-compose.yml` orquestrando o serviço `postgres` e a aplicação `locadora-api`.
- Verificação e teste de subida dos contêineres.

---

## Complexity Tracking

| Decisão Arquitetural | Por que é necessária | Alternativa mais simples rejeitada por que |
|---|---|---|
| **Spring Data Specification** | Permite combinar filtros dinâmicos opcionais (categoria, modelo, status, período, cliente) de forma performática via SQL único no banco | Múltiplos métodos `findBy...` no repositório geram explosão combinatória inviável |
| **OAuth2 Resource Server / JOSE** | Padrão nativo do Spring Security moderno para tokens JWT stateless desacoplados | Filtro JWT artesanal legado com `io.jsonwebtoken` (JJWT) que exige manutenção manual e reinventa parsing de claims |
| **Java Records para DTOs** | Imutabilidade garantida pelo compilador, sintaxe concisa sem boilerplate e suporte nativo a Bean Validation | Classes Java tradicionais com Lombok `@Data` que violam imutabilidade de contratos de entrada/saída |
