# Tasks: Vehicle Rental API (Locadora API)

**Input**: Design documents from `specs/001-vehicle-rental-api/` (`spec.md`, `plan.md`, `data-model.md`, `contracts/`, `research.md`, `quickstart.md`)  
**Prerequisites**: `plan.md`, `spec.md`, `data-model.md`, `contracts/`  
**Constitution Authority**: `.specify/memory/constitution.md`  

Organização estruturada rigorosamente nas seis fases do plano arquitetural, com rastreabilidade direta para as cinco histórias de usuário (`[US1]` a `[US5]`) e verificação objetiva definida para cada fase.

---

## Phase 1: Domínio e Repositories

**Objetivo**: Estabelecer a fundação do projeto Spring Boot, entidades JPA com Lombok seletivo, objetos embutidos, enums como STRING, Spring Data JPA Repositories e Specifications para filtros dinâmicos.  
**Verificação Objetiva**: Execução de `.\mvnw.cmd test-compile` com sucesso absoluto, sem erros de compilação ou inconsistências de anotações JPA.

- [X] T001 Inicializar estrutura do projeto Maven com Java 21, Spring Boot, Maven Wrapper e classe principal em `src/main/java/br/edu/uea/locadora/LocadoraApiApplication.java`
- [X] T002 [P] Configurar arquivos de propriedades Spring em `src/main/resources/application.properties` (definindo `spring.profiles.active=dev`) e `src/main/resources/application-dev.properties` (H2 em memória `jdbc:h2:mem:locadoradb`, console H2 habilitado)
- [X] T003 [P] [US1] Criar enum `StatusVeiculo` com valores `DISPONIVEL`, `RESERVADO`, `EM_USO`, `INATIVO` em `src/main/java/br/edu/uea/locadora/model/enums/StatusVeiculo.java`
- [X] T004 [P] [US2] Criar enum `StatusReserva` com valores `PENDENTE`, `RESERVADA`, `EM_ANDAMENTO`, `CONCLUIDA`, `CANCELADA` em `src/main/java/br/edu/uea/locadora/model/enums/StatusReserva.java`
- [X] T005 [P] [US3] Criar enums `StatusPagamento` (`PENDENTE`, `APROVADO`, `RECUSADO`) e `FormaPagamento` (`PIX`, `CARTAO_CREDITO`, `CARTAO_DEBITO`) em `src/main/java/br/edu/uea/locadora/model/enums/StatusPagamento.java` e `FormaPagamento.java`
- [X] T006 [P] [US1] Criar objeto de valor `@Embeddable` `Endereco` com campos `logradouro`, `numero`, `complemento`, `bairro`, `cep`, `cidade`, `estado` em `src/main/java/br/edu/uea/locadora/model/Endereco.java`
- [X] T007 [P] [US1] Criar entidade JPA `Categoria` (codigo Long PK, nome String not null, valorDiaria BigDecimal not null min 0.01) com `@Getter`, `@Setter`, `@NoArgsConstructor(access = AccessLevel.PROTECTED)` em `src/main/java/br/edu/uea/locadora/model/Categoria.java`
- [X] T008 [P] [US1] Criar entidade JPA `Veiculo` (codigo Long PK, placa unique not null, modelo, marca, ano, status `StatusVeiculo` STRING, categoria `Categoria` ManyToOne LAZY) em `src/main/java/br/edu/uea/locadora/model/Veiculo.java`
- [X] T009 [P] [US1] Criar entidade JPA `Cliente` (codigo Long PK, nome, cnh unique not null, telefone, ativo Boolean default true, endereco `Endereco` `@Embedded`) em `src/main/java/br/edu/uea/locadora/model/Cliente.java`
- [X] T010 [P] [US2] Criar entidade JPA `Reserva` (codigo Long PK, dataReserva, dataRetirada, dataDevolucao, valorTotal BigDecimal, motivoCancelamento, status `StatusReserva` STRING, cliente `Cliente` ManyToOne LAZY sem cascade remove, veiculo `Veiculo` ManyToOne LAZY sem cascade remove) em `src/main/java/br/edu/uea/locadora/model/Reserva.java`
- [X] T011 [P] [US3] Criar entidade JPA `Pagamento` (codigo Long PK, dataPagamento, valor BigDecimal positive, formaPagamento `FormaPagamento` STRING, status `StatusPagamento` STRING, codigoTransacao, reserva `Reserva` ManyToOne LAZY sem cascade remove) em `src/main/java/br/edu/uea/locadora/model/Pagamento.java`
- [ ] T012 [P] [US5] Criar entidades JPA `Usuario` e `Permissao` com associação `@ManyToMany` via tabela `usuario_permissao` em `src/main/java/br/edu/uea/locadora/model/Usuario.java` e `Permissao.java` (Adiado para Fase 4)
- [X] T013 [P] [US1] Criar interfaces `CategoriaRepository` e `VeiculoRepository` estendendo `JpaRepository` e `JpaSpecificationExecutor` em `src/main/java/br/edu/uea/locadora/repository/CategoriaRepository.java` e `VeiculoRepository.java`
- [X] T014 [P] [US1] Criar interface `ClienteRepository` estendendo `JpaRepository` e `JpaSpecificationExecutor` em `src/main/java/br/edu/uea/locadora/repository/ClienteRepository.java`
- [X] T015 [P] [US2] Criar interface `ReservaRepository` estendendo `JpaRepository` e `JpaSpecificationExecutor` com consulta de sobreposição de reservas em `src/main/java/br/edu/uea/locadora/repository/ReservaRepository.java`
- [X] T016 [P] [US3] Criar interface `PagamentoRepository` estendendo `JpaRepository` em `src/main/java/br/edu/uea/locadora/repository/PagamentoRepository.java`
- [ ] T017 [P] [US5] Criar interfaces `UsuarioRepository` e `PermissaoRepository` em `src/main/java/br/edu/uea/locadora/repository/UsuarioRepository.java` e `PermissaoRepository.java` (Adiado para Fase 4)
- [X] T018 [P] [US5] Implementar `VeiculoSpecification` para filtros combinados (AND) por categoriaCodigo, status e modelo com like em `src/main/java/br/edu/uea/locadora/repository/spec/VeiculoSpecification.java`
- [X] T019 [P] [US5] Implementar `ReservaSpecification` para filtros combinados (AND) por dataRetirada (início/fim), clienteCodigo, veiculoCodigo e status em `src/main/java/br/edu/uea/locadora/repository/spec/ReservaSpecification.java`
- [X] T020 [P] [US5] Implementar `ClienteSpecification` para busca dinâmica por parte do nome (case-insensitive) ou CNH em `src/main/java/br/edu/uea/locadora/repository/spec/ClienteSpecification.java`

---

## Phase 2: Serviços e Regras de Negócio

**Objetivo**: Implementar a lógica de negócios da locadora com injeção por construtor, transações declarativas, validações de integridade, bloqueio de clientes inativos, verificação atômica de sobreposição e ciclo de vida de reservas.  
**Verificação Objetiva**: Execução de `.\mvnw.cmd test` com 100% de sucesso nos testes unitários de `ReservaService` e `PagamentoService`.

- [X] T021 [P] Criar exceções de domínio `RegraDeNegocioException` e `RecursoNaoEncontradoException` em `src/main/java/br/edu/uea/locadora/service/exception/`
- [X] T022 [US1] Implementar `CategoriaService` com CRUD e validação de exclusão protegida caso possua veículos associados em `src/main/java/br/edu/uea/locadora/service/CategoriaService.java`
- [X] T023 [US1] Implementar `VeiculoService` com CRUD, verificação de placa única e alteração de status em `src/main/java/br/edu/uea/locadora/service/VeiculoService.java`
- [X] T024 [US1] Implementar `ClienteService` com CRUD, verificação de CNH única e controle de ativação/inativação em `src/main/java/br/edu/uea/locadora/service/ClienteService.java`
- [X] T025 [US2] Implementar método de criação de reserva em `ReservaService` validando cliente ativo, cronologia (`dataRetirada >= hoje` e `dataRetirada < dataDevolucao`), cálculo do valor total por diárias e inicialização com status `PENDENTE` em `src/main/java/br/edu/uea/locadora/service/ReservaService.java`
- [X] T026 [US2] Implementar verificação de sobreposição de reservas em `ReservaService` impedindo agendamentos para o mesmo veículo com status `RESERVADA` ou `EM_ANDAMENTO` no mesmo intervalo temporal em `src/main/java/br/edu/uea/locadora/service/ReservaService.java`
- [X] T027 [US3] Implementar `PagamentoService` com validação de valor positivo, verificação de reserva em status `PENDENTE` e atualização automática para `RESERVADA` (veículo para `RESERVADO`) quando o pagamento for `APROVADO` em `src/main/java/br/edu/uea/locadora/service/PagamentoService.java`
- [X] T028 [US4] Implementar operações de ciclo de vida em `ReservaService`: registro de retirada (`EM_ANDAMENTO`/`EM_USO`), devolução (`CONCLUIDA`/`DISPONIVEL`) e cancelamento justificado exclusivo para status `PENDENTE` ou `RESERVADA` (liberando veículo para `DISPONIVEL`) em `src/main/java/br/edu/uea/locadora/service/ReservaService.java`
- [ ] T029 [US5] Implementar `UsuarioService` para recuperação e autenticação de usuários por email com suas permissões em `src/main/java/br/edu/uea/locadora/service/UsuarioService.java` (Adiado para Fase 4)
- [X] T030 [P] [US2] Criar testes unitários para `ReservaService` validando datas inválidas, cliente inativo e conflito de sobreposição em `src/test/java/br/edu/uea/locadora/service/ReservaServiceTest.java`
- [X] T031 [P] [US3] Criar testes unitários para `PagamentoService` validando aprovação de pagamento, recusa e bloqueio de reservas não pendentes em `src/test/java/br/edu/uea/locadora/service/PagamentoServiceTest.java`

---

## Phase 3: DTOs, Controllers, Filtros e Tratamento de Exceções

**Objetivo**: Expor os endpoints REST utilizando exclusivamente Java `record`s como DTOs, validações com Bean Validation, paginação dinâmica com desempate por código e tratamento global de erros retornando HTTP 400, 404 e 409.  
**Verificação Objetiva**: Execução de testes de integração com MockMvc validando que payloads válidos respondem 200/201, validações retornam 400, recursos ausentes retornam 404 e conflitos de negócio retornam 409.

- [X] T032 [P] [US1] Criar DTOs `CategoriaRequestDTO` e `CategoriaResponseDTO` com Bean Validation em `src/main/java/br/edu/uea/locadora/dto/`
- [X] T033 [P] [US1] Criar DTOs `VeiculoRequestDTO` e `VeiculoResponseDTO` com Bean Validation em `src/main/java/br/edu/uea/locadora/dto/`
- [X] T034 [P] [US1] Criar DTOs `ClienteRequestDTO`, `ClienteResponseDTO` e `EnderecoDTO` com Bean Validation em `src/main/java/br/edu/uea/locadora/dto/`
- [X] T035 [P] [US2] Criar DTOs `ReservaRequestDTO`, `ReservaResponseDTO` e `CancelamentoReservaDTO` com Bean Validation em `src/main/java/br/edu/uea/locadora/dto/`
- [X] T036 [P] [US3] Criar DTOs `PagamentoRequestDTO` e `PagamentoResponseDTO` com Bean Validation em `src/main/java/br/edu/uea/locadora/dto/`
- [X] T037 [P] Criar DTO de erro `ApiErrorResponse` (`timestamp`, `status`, `erro`, `mensagem`, `detalhes`) / RFC 7807 em `src/main/java/br/edu/uea/locadora/dto/`
- [X] T038 [P] Implementar `GlobalExceptionHandler` com `@RestControllerAdvice` tratando `MethodArgumentNotValidException` (400), `RecursoNaoEncontradoException` (404) e `RegraDeNegocioException` / violação de unicidade (409) em `src/main/java/br/edu/uea/locadora/controller/exception/GlobalExceptionHandler.java`
- [X] T039 [US1] Implementar `CategoriaController` com endpoints CRUD e paginação em `src/main/java/br/edu/uea/locadora/controller/CategoriaController.java`
- [X] T040 [US1] Implementar `VeiculoController` com endpoints CRUD, alteração de status e listagem paginada com filtros dinâmicos via `VeiculoSpecification` em `src/main/java/br/edu/uea/locadora/controller/VeiculoController.java`
- [X] T041 [US1] Implementar `ClienteController` com endpoints CRUD, ativação/inativação e busca paginada via `ClienteSpecification` em `src/main/java/br/edu/uea/locadora/controller/ClienteController.java`
- [X] T042 [US2] Implementar `ReservaController` com endpoint POST de criação e GET paginado com filtros combinados (AND) via `ReservaSpecification` (página 0, tamanho 20 max 100, desempate por codigo ASC) em `src/main/java/br/edu/uea/locadora/controller/ReservaController.java`
- [X] T043 [US4] Implementar endpoints de ciclo de vida em `ReservaController` (`POST /{id}/retirada`, `POST /{id}/devolucao` e `POST /{id}/cancelar` com justificativa obrigatória) em `src/main/java/br/edu/uea/locadora/controller/ReservaController.java`
- [X] T044 [US3] Implementar `PagamentoController` com endpoints POST de registro de pagamento e GET de consulta em `src/main/java/br/edu/uea/locadora/controller/PagamentoController.java`

---

## Phase 4: Segurança e JWT

**Objetivo**: Implementar controle de acesso baseado em Spring Security, OAuth2 Resource Server / JOSE, stateless JWT e perfis de permissão (`ROLE_ADMIN`, `ROLE_ATENDENTE`, `ROLE_CLIENTE`).  
**Verificação Objetiva**: Testes de requisição HTTP verificando emissão bem-sucedida do token no endpoint `/api/auth/login`, acesso liberado com token e resposta 401/403 em endpoints protegidos sem credenciais apropriadas.

- [X] T045 [P] [US5] Criar DTOs `LoginRequestDTO` e `TokenResponseDTO` em `src/main/java/br/edu/uea/locadora/dto/`
- [X] T046 [US5] Implementar `JwtService` com Nimbus JOSE para geração e validação de tokens JWT stateless com expiração configurável em `src/main/java/br/edu/uea/locadora/security/JwtService.java`
- [X] T047 [US5] Implementar `UserDetailsServiceImpl` implementando `UserDetailsService` do Spring Security carregando `Usuario` com suas permissões em `src/main/java/br/edu/uea/locadora/security/UserDetailsServiceImpl.java`
- [X] T048 [US5] Configurar `SecurityConfig` com `SecurityFilterChain` (sessão STATELESS, CSRF desabilitado, decodificador JWT e regras de autorização por endpoint conforme especificação de perfis) em `src/main/java/br/edu/uea/locadora/security/SecurityConfig.java`
- [X] T049 [US5] Implementar `AuthController` com endpoint público `POST /api/auth/token` e `/api/auth/login` retornando token JWT e dados do usuário em `src/main/java/br/edu/uea/locadora/controller/AuthController.java`

---

## Phase 5: Swagger OpenAPI e Coleção Insomnia

**Objetivo**: Disponibilizar documentação OpenAPI interativa através de springdoc-openapi webmvc-ui e exportar arquivo de coleção para clientes de API REST (Insomnia).  
**Verificação Objetiva**: Acesso a `http://localhost:8080/swagger-ui.html` carregando a documentação completa dos esquemas e endpoints, e arquivo `docs/insomnia_collection.json` válido para importação.

- [X] T050 [P] Configurar bean `OpenAPI` com informações gerais da Locadora API, esquemas de segurança Bearer JWT e tags descritivas em `src/main/java/br/edu/uea/locadora/config/OpenApiConfig.java`
- [X] T051 [P] Anotar controladores REST com `@Tag`, `@Operation` e `@ApiResponse` documentando códigos 200, 201, 400, 404 e 409
- [X] T052 [P] Criar arquivo de exportação de coleção Insomnia com todas as rotas da API, autenticação e variáveis de ambiente em `docs/insomnia_collection.json` e `insomnia-collection.json`

---

## Phase 6: Docker Compose e Produção

**Objetivo**: Configurar ambiente produtivo reproduzível com PostgreSQL, migrações automatizadas via Flyway e orquestração por Docker Compose.  
**Verificação Objetiva**: Execução de `docker compose config` validada com sucesso e inicialização funcional do banco PostgreSQL e aplicação com schema Flyway aplicado.

- [X] T053 [P] Criar script de migração Flyway inicial `V1__criar_tabelas.sql` e `V2__inserir_permissoes.sql` em `src/main/resources/db/migration/`
- [X] T054 [P] Configurar `src/main/resources/application-prod.properties` com conexão PostgreSQL, Flyway ativo e `spring.jpa.hibernate.ddl-auto=validate`
- [X] T055 [P] Criar carga de dados iniciais e bootstrap de administrador em `DevDataLoader.java`, `AdminBootstrapRunner.java` e `data.sql`
- [X] T056 [P] Criar `Dockerfile` multi-stage para construção e empacotamento da aplicação em contêiner em `Dockerfile`
- [X] T057 Criar `compose.yaml` orquestrando os serviços `db` (PostgreSQL 16 com volume persistente e healthcheck) e `api` com variáveis de ambiente sincronizadas e perfil prod

---

## Dependencies & Execution Order

### Phase Dependencies
1. **Phase 1 (Domínio e Repositories)**: Sem dependências prévias — inicialização imediata.
2. **Phase 2 (Serviços e Regras de Negócio)**: Depende da conclusão da Phase 1 (entidades e repositórios prontos).
3. **Phase 3 (DTOs, Controllers e Filtros)**: Depende da Phase 2 (serviços com regras de negócio e exceções implementados).
4. **Phase 4 (Segurança e JWT)**: Depende da Phase 3 (endpoints base prontos para proteção por autenticação).
5. **Phase 5 (Swagger e Insomnia)**: Depende da Phase 4 (rotas finais com segurança mapeada).
6. **Phase 6 (Docker Compose e Produção)**: Depende das fases anteriores (build da aplicação e migração Flyway consolidada).

### User Story Mapping
- **US1 (P1 - Gestão Cadastral)**: T003, T006, T007, T008, T009, T013, T014, T022, T023, T024, T032, T033, T034, T039, T040, T041
- **US2 (P2 - Validação de Reservas e Sobreposição)**: T004, T010, T015, T025, T026, T030, T035, T042
- **US3 (P3 - Pagamento e Confirmação)**: T005, T011, T016, T027, T031, T036, T044
- **US4 (P4 - Ciclo de Vida: Retirada, Devolução, Cancelamento)**: T028, T043
- **US5 (P5 - Autenticação JWT e Filtros Avançados)**: T012, T017, T018, T019, T020, T029, T045, T046, T047, T048, T049, T050, T051, T052
- **Infraestrutura / Setup Compartilhado**: T001, T002, T021, T037, T038, T053, T054, T055, T056, T057

---

## Parallel Execution Examples

```bash
# Execução paralela de entidades de domínio na Phase 1:
- T003: Criar enum StatusVeiculo em model/enums/
- T004: Criar enum StatusReserva em model/enums/
- T005: Criar enums StatusPagamento e FormaPagamento em model/enums/
- T006: Criar Endereco em model/
- T007: Criar Categoria em model/
- T008: Criar Veiculo em model/
- T009: Criar Cliente em model/

# Execução paralela de DTOs na Phase 3:
- T032: CategoriaRequestDTO / ResponseDTO
- T033: VeiculoRequestDTO / ResponseDTO
- T034: ClienteRequestDTO / ResponseDTO
- T035: ReservaRequestDTO / ResponseDTO
- T036: PagamentoRequestDTO / ResponseDTO
```

---

## Implementation Strategy (MVP & Incremental Delivery)

1. **MVP (Phase 1 + 2 + 3 para US1 e US2)**:
   - Permite cadastrar veículos, clientes e realizar reservas com validação temporal no banco H2.
2. **Incremento Comercial (US3 + US4)**:
   - Adiciona liquidação de pagamentos, transição para confirmada e controle físico de pátio (retirada/devolução/cancelamento).
3. **Incremento de Segurança e Documentação (Phase 4 + Phase 5)**:
   - Aplica barreiras de acesso com JWT e expõe Swagger UI interativo.
4. **Incremento de Produção (Phase 6)**:
   - Entrega Docker Compose com PostgreSQL e migrações Flyway.
