# Research & Technical Decisions: Vehicle Rental API

**Feature**: `001-vehicle-rental-api`  
**Date**: 2026-11-29  
**Status**: Resolved  

---

## 1. Stack Tecnológica e Versões Base

### Decisão
- **Linguagem**: Java 21 (LTS) aproveitando `records`, pattern matching e virtual threads quando oportuno.
- **Build Tool**: Maven Wrapper (`./mvnw`).
- **Framework Principal**: Spring Boot (Web MVC, Data JPA, Validation, Security).
- **Segurança**: `spring-boot-starter-oauth2-resource-server` com processamento JOSE/Nimbus JWT para autenticação stateless sem estado de sessão.
- **Documentação de API**: `springdoc-openapi-starter-webmvc-ui` (versão 3.2.0 / Springdoc 2.8+ compatível com Spring Boot moderno).
- **Persistência**: Spring Data JPA com Hibernate ORM.
- **Bancos de Dados**:
  - Perfil `dev`: H2 Database em memória (`jdbc:h2:mem:locadoradb;DB_CLOSE_DELAY=-1`).
  - Perfil `prod`: PostgreSQL 16+ via Docker Compose e conexão JDBC.
- **Migrações**: Flyway (`db/migration/V1__*.sql`) ativo no perfil `prod`.

### Rationale
A combinação Java 21 + Spring Boot + Spring Data JPA + Security Resource Server constitui o ecossistema corporativo padrão para APIs REST didáticas e de produção, proporcionando robustez, tipagem estrita e documentação automatizada via OpenAPI/Swagger.

### Alternativas Consideradas
- *Spring Boot com YAML*: Rejeitado devido à regra constitucional inegociável de uso exclusivo de arquivos `.properties`.
- *Spring Security com Session Cookies*: Rejeitado por violar o desacoplamento de clientes e a arquitetura stateless REST solicitada com JWT.
- *Lombok @Data em entidades*: Rejeitado por violar o princípio de segurança de JPA (riscos de `StackOverflowError` e corrupção de coleções hash).

---

## 2. Autenticação JWT e Autorização com Spring Security & JOSE

### Decisão
- Implementar emissão de JWT através de endpoint de login (`POST /api/auth/login`) que valida credenciais de `Usuario` e codifica claims padrão (`sub`, `roles`, `iat`, `exp`).
- Utilizar `JwtEncoder` e `JwtDecoder` baseados em Nimbus JOSE com chave simétrica (HMAC-SHA256 com segredo configurável via `.properties`) ou par de chaves RSA.
- Configurar `SecurityFilterChain` com:
  - Sessão: `SessionCreationPolicy.STATELESS`
  - CSRF desabilitado para API REST
  - CORS configurado para clientes web/Swagger
  - Mapeamento de perfis (`Admin`, `Atendente`, `Cliente`) para `GrantedAuthority` com prefixo `ROLE_`.
  - Regras de autorização por endpoint:
    - `/api/auth/**`, `/swagger-ui/**`, `/v3/api-docs/**`: públicos (`permitAll`).
    - `/api/categorias/**`, `/api/veiculos/**` (escrita): restritos a `Admin`.
    - `/api/veiculos` e `/api/categorias` (leitura): autenticado para todos.
    - `/api/clientes/**`: `Admin` e `Atendente` (clientes consultam/atualizam apenas seu próprio perfil).
    - `/api/reservas/**` (retirada/devolução): `Atendente` e `Admin`.
    - `/api/reservas` (criação): `Cliente`, `Atendente`, `Admin`.
    - `/api/pagamentos/**`: `Cliente`, `Atendente`, `Admin`.

### Rationale
Garante aderência aos requisitos de perfil de acesso (`Admin` com acesso irrestrito, `Atendente` operando balcão e validações, `Cliente` reservando e consultando), mantendo o padrão OAuth2 Resource Server limpo e nativo do Spring Security.

---

## 3. Estratégia de Mapeamento JPA e Relacionamentos

### Decisão
- **Endereco**: Anotado com `@Embeddable` em `Endereco` e `@Embedded` em `Cliente`. Sem tabela separada; colunas embutidas diretamente na tabela `cliente`.
- **Relacionamentos ManyToOne**:
  - `Reserva` $\rightarrow$ `Cliente`: `@ManyToOne(fetch = FetchType.LAZY)` sem cascade REMOVE.
  - `Reserva` $\rightarrow$ `Veiculo`: `@ManyToOne(fetch = FetchType.LAZY)` sem cascade REMOVE.
  - `Veiculo` $\rightarrow$ `Categoria`: `@ManyToOne(fetch = FetchType.LAZY)`.
  - `Pagamento` $\rightarrow$ `Reserva`: `@ManyToOne(fetch = FetchType.LAZY)`.
- **Relacionamentos ManyToMany**:
  - `Usuario` $\leftrightarrow$ `Permissao`: `@ManyToMany(fetch = FetchType.LAZY)` com `@JoinTable(name = "usuario_permissao", joinColumns = @JoinColumn(name = "usuario_id"), inverseJoinColumns = @JoinColumn(name = "permissao_id"))`.
- **Enums**: Anotados com `@Enumerated(EnumType.STRING)` para legibilidade e independência de ordem ordinal.
- **Valores Monetários**: Sempre representados com `java.math.BigDecimal` com precisão adequada (ex: `numeric(12, 2)`).
- **Anotações Lombok em Entidades**:
  - `@Getter`, `@Setter`, `@NoArgsConstructor(access = AccessLevel.PROTECTED)`.
  - `equals` e `hashCode` implementados comparando exclusivamente o identificador natural ou chave primária (`codigo`), garantindo consistência com proxies do Hibernate.

---

## 4. Filtros Dinâmicos com Spring Data Specification e Paginação

### Decisão
- Repositories estendem `JpaRepository<T, Long>` e `JpaSpecificationExecutor<T>`.
- Implementar classes utilitárias de `Specification` para montagem dinâmica de predicados combinados com `AND`:
  - `VeiculoSpecification`: filtros por categoria (ID), status (`StatusVeiculo`) e modelo (busca parcial com `like`).
  - `ReservaSpecification`: filtros por período (retirada entre `inicio` e `fim`), cliente (ID), veículo (ID) e status (`StatusReserva`).
  - `ClienteSpecification`: busca por parte do nome (`like %termo%`) ou CNH exata.
- **Paginação**:
  - Página inicial: `0` (padrão Spring Data).
  - Tamanho padrão: `20` itens por página.
  - Tamanho máximo aceito: `100` itens (valores superiores são limitados para proteger a memória).
  - Ordenação com desempate: toda requisição de ordenação inclui obrigatoriamente `codigo ASC` (ou `DESC`) como critério final de ordenação para evitar instabilidade na paginação de bancos relacionais.

---

## 5. Regras de Negócio e Concorrência de Reservas

### Decisão
- **Validação Cronológica**: `dataRetirada >= LocalDate.now()` e `dataRetirada < dataDevolucao`.
- **Cálculo de Diárias**: `dias = ChronoUnit.DAYS.between(dataRetirada, dataDevolucao); if (dias == 0) dias = 1; valorTotal = categoria.getValorDiaria().multiply(BigDecimal.valueOf(dias))`.
- **Prevenção de Sobreposição de Reservas**:
  - Consulta no repository para verificar se existe reserva para o mesmo veículo com status em (`RESERVADA`, `EM_ANDAMENTO`) onde:
    `dataRetirada < :novaDevolucao AND dataDevolucao > :novaRetirada`.
  - Se existir sobreposição, lançar `RegraDeNegocioException` mapeada para HTTP 409 (Conflict).
- **Transições de Status de Reserva**:
  - Criação $\rightarrow$ `PENDENTE`.
  - Pagamento `APROVADO` $\rightarrow$ Reserva muda para `RESERVADA` e Veículo para `RESERVADO`.
  - Retirada do veículo $\rightarrow$ Reserva muda para `EM_ANDAMENTO` e Veículo para `EM_USO`.
  - Devolução física $\rightarrow$ Reserva muda para `CONCLUIDA` e Veículo volta para `DISPONIVEL`.
  - Cancelamento $\rightarrow$ Permitido somente para status `PENDENTE` ou `RESERVADA`, exigindo campo `motivoCancelamento` não nulo/não vazio; Veículo volta para `DISPONIVEL`.

---

## 6. Tratamento Global de Exceções

### Decisão
Utilizar `@RestControllerAdvice` padronizando respostas de erro com formato JSON estruturado (RFC 7807 ProblemDetail ou classe `ApiErrorResponse` com timestamp, status, mensagem e detalhes de campos inválidos):
- **HTTP 400 Bad Request**: Erros de validação do Bean Validation (`MethodArgumentNotValidException`), formato de payload incorreto ou parâmetros inválidos.
- **HTTP 404 Not Found**: Recursos não encontrados (`RecursoNaoEncontradoException` ou `EntityNotFoundException`).
- **HTTP 409 Conflict**: Violações de regras de negócio (`RegraDeNegocioException`, datas conflitantes, cancelamento ilegítimo, cliente inativo tentando reservar, duplicidade de placa ou CNH).
