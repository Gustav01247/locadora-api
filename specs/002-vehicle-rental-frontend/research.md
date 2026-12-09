# Phase 0 Research & Technical Analysis: Frontend Angular (`002-vehicle-rental-frontend`)

**Data**: 2026-12-02  
**Feature**: `specs/002-vehicle-rental-frontend`  
**Referências inspecionadas**: `specs/001-vehicle-rental-api/spec.md`, `docs/model_diagram.jpg`, `docs/tutorial-frontend.md`, `docs/design/mapa-telas.md`, controllers/DTOs/services/security da API Spring Boot e MCP Figma (`zlpZnNYesqQtGFaMGyLP6t`).

---

## 1. Verificação do Ambiente e Funcionamento Atual da API

- **Backend Spring Boot**:
  - Execução de `.\mvnw.cmd test -q` concluída com **exit code 0** (30 testes passando sem falhas).
  - Stack atual: Java 21, Spring Boot `4.1.3`, Spring Security OAuth2 Resource Server (JWT HS256), Spring Data JPA, SpringDoc OpenAPI (Swagger UI habilitado apenas no perfil `dev`), Flyway (`V1__criar_tabelas.sql`, `V2__inserir_permissoes.sql`), PostgreSQL 16 (`prod`) e H2 em memória (`dev`).
  - Configuração Spring 100% em `.properties` (`application.properties`, `application-dev.properties`, `application-prod.properties`).
  - Arquivos atualmente na raiz do repositório: `pom.xml`, `src/`, `mvnw`, `mvnw.cmd`, `.mvn/`, `Dockerfile`, `compose.yaml`, `insomnia-collection.json`.
  - Docker CLI instalado; daemon Docker Desktop encontrava-se desligado no momento da inspeção (validação de build/Compose ocorrerá na Fase 5).
- **Ambiente Frontend**:
  - `node`: `v26.13.0`
  - `npm`: `11.20.0`
  - `ng` global: não instalado (utilizar `npx -y @angular/cli@21` na geração do projeto e `npm` scripts locais com lockfile fixado).
  - Compatibilidade verificada no registro npm: `@angular/cli@21` (`v21-lts`, `21.2.31`) e `@angular/material@21` (`v21-lts`, `21.2.14`) suportam `node: "^20.19.0 || ^22.12.0 || >=24.0.0"`, operando tanto no host local (`Node 26.13.0`) quanto em imagem Docker LTS (`node:22-alpine`).

---

## 2. Decisões Técnicas Consolidadas

### Decisão 1: Stack Angular 21 LTS Standalone + Angular Material 21
- **Decision**: Adotar Angular 21 LTS (`21.2.x`) com componentes standalone, `@angular/router`, `ReactiveFormsModule`, `provideHttpClient(withInterceptors([...]))`, `@angular/material@21` e Material Icons (`Roboto` + `Material Icons`), sem NgRx, Nx ou SSR, com dependências fixadas em `frontend/package-lock.json`.
- **Rationale**: Compatível com Node 26 local e Node 22 LTS no Docker; standalone simplifica a arquitetura sem NgModules; Angular Signals + serviços tipados cobrem todo estado local/sessão sem complexidade de NgRx; Material Icons e Roboto coincidem exatamente com o protótipo Figma.
- **Alternatives considered**: Angular 22 (`latest`) — descartado em favor da linha LTS (`v21-lts`) para maior estabilidade em contêiner Node 22 LTS; NgRx/Nx — explicitamente vetados por complexidade desnecessária.

### Decisão 2: Autenticação JWT em Memória, Interceptor Seletivo e Guards por Role Real
- **Decision**:
  - Consumir `POST /api/auth/token` (enviando `{ email, senha }`).
  - Armazenar `accessToken`, `email`, `roles` (e `clienteCodigo`, após ajuste mínimo na Fase 3) **exclusivamente em memória** em `AuthService` (via Angular `signal`), sem `localStorage`/`sessionStorage` e sem logging de credenciais/tokens.
  - Preservar os valores exatos de roles emitidos pela API (`ROLE_ADMIN`, `ROLE_ATENDENTE`, `ROLE_CLIENTE`), filtrando autoridades auxiliares do Spring Security 7 (ex.: `FACTOR_PASSWORD`) apenas na exibição visual de perfil.
  - `authInterceptor`: anexa `Authorization: Bearer <token>` somente em requisições destinadas à base `/api` (exceto `/api/auth/token` e `/api/auth/login`), trata `401` limpando sessão e redirecionando para `/login`, e propaga `403` para tela/feedback de acesso negado.
  - `authGuard` e `roleGuard`: protegem rotas conforme perfil, complementando (nunca substituindo) o `SecurityFilterChain` do backend.
- **Rationale**: Atende integralmente aos requisitos de segurança do tutorial e da especificação, espelhando exatamente o contrato do `JwtService` e `SecurityConfig`.
- **Alternatives considered**: Persistência em `sessionStorage`/`localStorage` — explicitamente proibida pela especificação ("ao recarregar, solicitar novo login").

### Decisão 3: Arquitetura de Componentes Reutilizáveis (Sem Duplicação por Perfil ou Modo)
- **Decision**: Construir um único `AppShellComponent` com menu dirigido por lista declarativa filtrada por permissão (`ROLE_ADMIN`, `ROLE_ATENDENTE`, `ROLE_CLIENTE`), e reutilizar:
  - Um componente de listagem/filtro/paginação por recurso (com modo catálogo integrado para `Cliente` em Veículos e escopo próprio em Reservas).
  - Um diálogo de formulário por recurso para criar/editar (`CategoriaFormDialogComponent`, `VeiculoFormDialogComponent`, `ClienteFormDialogComponent`, `UsuarioFormDialogComponent`), recebendo dados iniciais opcionais via `MAT_DIALOG_DATA`.
  - Componentes compartilhados em `shared/`: `StatusChipComponent`, `ConfirmDialogComponent`, `StateFeedbackComponent` (loading/vazio/erro), `PageHeaderComponent`, `ReservaTimelineComponent`.
- **Rationale**: Evita duplicação de telas entre perfis e reduz custo de manutenção e inconsistências visuais.
- **Alternatives considered**: Módulos separados `admin/` e `cliente/` — explicitamente vetado pela especificação e pelo tutorial.

### Decisão 4: Reorganização para Monorepositório (`backend/` e `frontend/`) na Fase 1
- **Decision**: Na Fase 1 (não nesta etapa de planejamento), mover `pom.xml`, `src/`, `mvnw`, `mvnw.cmd`, `.mvn/` e `Dockerfile` para `backend/` (mantendo `compose.yaml`, `.env`, `.env.example`, `.gitignore`, `.specify/`, `specs/`, `docs/`, `README.md` e `.git` na raiz). Criar `frontend/` via Angular CLI sem inicializar `.git` interno (`--skip-git`).
- **Rationale**: Isola builds Maven e Angular mantendo histórico Git único, specs centralizadas e volume PostgreSQL `locadora_pgdata` intacto.
- **Alternatives considered**: Manter backend na raiz com `frontend/` ao lado — descartado por misturar artefatos Java/Node na raiz e contrariar a orientação explícita do plano.

### Decisão 5: Base `/api`, Proxy Local e Reverse Proxy Nginx
- **Decision**: Toda chamada HTTP do frontend usa base relativa `/api`. Em desenvolvimento local, `frontend/proxy.conf.json` redireciona `/api` → `http://localhost:8080`. Em produção Docker Compose, o serviço `frontend` (multi-stage: build Angular + Nginx) serve o `outputPath` real detectado em `angular.json` na porta `127.0.0.1:4200:80` (ou `8081:80`, a definir explicitamente como `4200:80` para consistência com Angular), com fallback SPA (`try_files $uri $uri/ /index.html;`) e `location /api/ { proxy_pass http://api:8080/api/; }`.
- **Rationale**: Elimina CORS em produção, evita expor hostname Docker ao navegador e garante reload correto em rotas internas Angular.
- **Alternatives considered**: URL absoluta apontando para `http://localhost:8080` ou `http://api:8080` — descartado por quebrar em contêineres/origens distintas e violar a diretriz de mesma origem.

---

## 3. Inspeção Técnica da API Real e Lacunas de Contrato Identificadas

A inspeção completa de todos os 7 controllers, 19 DTOs, 3 specifications, 6 services, `SecurityConfig`, `JwtService`, `GlobalExceptionHandler` e `OpenApiConfig` revelou o contrato real e **6 lacunas objetivas** que exigem ajuste mínimo de backend ou tratamento explícito no frontend:

| # | Recurso / Fluxo | Situação Atual na API | Lacuna / Divergência | Ação Planejada (Fase) |
|---|---|---|---|---|
| **L1** | Retirada e Devolução de Reservas | `ReservaService` já implementa `registrarRetirada(codigo)` e `registrarDevolucao(codigo)` e `SecurityConfig` já libera `POST /api/reservas/*/retirada` e `POST /api/reservas/*/devolucao` para `ROLE_ADMIN`/`ROLE_ATENDENTE`. | `ReservaController` **não expõe** os dois endpoints HTTP. | **Ajuste mínimo de backend (Fase 3)**: expor `POST /api/reservas/{codigo}/retirada` e `POST /api/reservas/{codigo}/devolucao` em `ReservaController` retornando `200 OK` (`ReservaResponseDTO`), documentar no OpenAPI e cobrir com testes de integração. |
| **L2** | "Minhas reservas" e criação de reserva pelo `ROLE_CLIENTE` | `GET /api/clientes` retorna `403` para `ROLE_CLIENTE`; `Usuario` não tem FK para `Cliente`; `GET /api/reservas` lista todas as reservas e `POST /api/reservas` exige `clienteCodigo`. | Cliente não consegue descobrir seu próprio `clienteCodigo` nem ficar restrito às próprias reservas na API. | **Ajuste mínimo de backend (Fase 3)**: migração Flyway `V3__vincular_usuario_cliente.sql` adicionando `cliente_codigo` (nullable FK → `cliente`) em `usuario`; incluir `clienteCodigo` opcional em `TokenResponseDTO`; vincular `cliente@locadora.uea.edu.br` a um `Cliente` de teste no `DevDataLoader` (junto com categorias/veículos básicos de dev); restringir `GET/POST/PUT /api/reservas` e `POST /api/reservas/{codigo}/pagamentos` para `ROLE_CLIENTE` exclusivamente às reservas do seu `clienteCodigo` (retornando `403` se tentar acessar reserva de terceiros) + testes de integração. |
| **L3** | Atualização de `status` em `PUT /api/veiculos/{codigo}` | `VeiculoController.atualizar` envia `dto.status()` ao serviço, mas `VeiculoService.atualizar` não aplica `status` na entidade. | Editar status de um veículo (ex.: `DISPONIVEL` ↔ `INATIVO`) não persiste pelo `PUT`. | **Ajuste mínimo de backend (Fase 2)**: em `VeiculoService.atualizar`, aplicar `dadosAtualizados.getStatus()` quando não nulo (impedindo alterar manualmente para/de estados conflitantes se necessário) + teste unitário/integração. |
| **L4** | Atualização de `ativo` em `Cliente` | `ClienteService.atualizar` (`PUT`) não altera `ativo`; existe `PATCH /api/clientes/{codigo}/ativo` (`{ ativo }`). | Formulário de edição de cliente precisa acionar o endpoint certo. | **Tratamento no frontend (Fase 2)**: acionar `PATCH /api/clientes/{codigo}/ativo` no botão/toggle de ativar/inativar e, se `ativo` mudar no diálogo de edição, encadear o `PATCH` após o `PUT`. |
| **L5** | Busca de clientes por "nome ou CNH" | `ClienteSpecification.comFiltros(nome, cnh)` combina `nome` e `cnh` por `AND` (ambos com `LIKE %...%`). | Campo único de busca no protótipo precisa pesquisar por nome ou CNH sem zerar resultados. | **Tratamento no frontend (Fase 2)**: oferecer filtro claro (ou detectar busca numérica → `cnh` vs texto → `nome`, ou dois campos lado a lado Nome + CNH), preservando a semântica exata do contrato existente. |
| **L6** | Edição de usuário sem troca obrigatória de senha | `UsuarioService.atualizar` já preserva a senha atual quando `dto.senha()` é nula/vazia, porém `UsuarioRequestDTO` anota `senha` com `@NotBlank` + `@Size(min = 6)`. | Impossível editar apenas nome/e-mail/permissões sem reenviar nova senha de ≥ 6 caracteres. | **Ajuste mínimo de backend (Fase 4)**: introduzir `UsuarioAtualizacaoRequestDTO` (onde `senha` é opcional, validando mínimo 6 caracteres apenas se preenchida) em `PUT /api/usuarios/{codigo}` + teste. |

> **Observações adicionais confirmadas na inspeção**:
> - `CancelamentoReservaRequestDTO` usa o campo **`motivo`** na requisição (`PUT /api/reservas/{codigo}/cancelar`), enquanto `ReservaResponseDTO` retorna **`motivoCancelamento`**.
> - `PageResponse<T>` usa nomes em português: `conteudo`, `numero`, `tamanho`, `totalElementos`, `totalPaginas`.
> - Erros seguem RFC 7807 (`ProblemDetail`): `status`, `title`, `detail`, `type`, `timestamp` e `erros` (mapa `{ campo: mensagem }` em `400`).
> - Exclusões bloqueadas por integridade referencial (FK) já retornam `409 Conflict` via `GlobalExceptionHandler.handleDataIntegrityViolation`.
> - `TokenResponseDTO` emitido pelo Spring Security 7 pode incluir `"FACTOR_PASSWORD"` na lista `roles` além de `"ROLE_ADMIN"` / `"ROLE_ATENDENTE"` / `"ROLE_CLIENTE"`.

---

## 4. Auditoria Inicial via MCP Figma (`2:3584`, `2:32`, `2:1127`)

Todos os 3 frames iniciais foram consultados via `get_design_context` com **sucesso completo (`Sparse: False`, nenhum frame indisponível)**:

### 4.1 Tokens Visuais Extraídos (Comuns a Todo o Sistema)
- **Tipografia**: `Roboto` (`Regular 400`, `Medium 500`, `Bold 700`) e ícones `Material Icons` (`Regular`).
- **Paleta Principal (Marca Via)**:
  - Fundo lateral / hero institucional (Petrol escuro): `#102F3A`
  - Item ativo do menu lateral: `#254B59`
  - Ação primária / botão principal / destaque de link: `#125A70`
  - Acento da marca / ícones destacados: `#F5AD43` (âmbar/dourado)
  - Fundo geral da área de conteúdo: `#F4F6F8`
  - Superfície de cards e topbar: `#FFFFFF` com borda `#E7ECF0` / `#DFE6EB`
  - Superfície suave de destaque (cards de veículo): `#EDF5F7`
  - Texto principal: `#172F3B` | Texto secundário: `#617582` | Texto auxiliar em fundo escuro: `#C2D2D9`, `#A8C5CF`, `#9CB8C3`, `#8EAAB7`
- **Chips de Status (identificados no Dashboard e Catálogo)**:
  - Pendente / atenção: fundo `#FFF1CB`, texto `#815B00`
  - Reservada / informativo: fundo `#E5EFFC`, texto `#285DA0`
  - Em andamento / em uso: fundo `#E9E8FD`, texto `#5448A5`
  - Disponível / concluída / ativo: destaque verde `#216547`
- **Geometria e Layout**:
  - Menu lateral fixo (desktop): largura `232px`, padding `32px 20px`, itens `48px` de altura com `border-radius: 10px`.
  - Barra superior (`topbar`): altura `76px`, fundo `#FFFFFF`, padding horizontal `32px`, exibe contexto/breadcrumb à esquerda e identificação do usuário + botão sair à direita.
  - Botões primários/secundários em formato pílula: `height: 44px` (ou `48px` no login), `border-radius: 24px`.
  - Cards: `border-radius: 14px` (banner principal `16px`), padding `22px 24px`, borda `1px solid #E7ECF0`.

### 4.2 Estrutura dos 3 Frames Consultados e Diferenças entre Perfis
1. **Login (`2:3584` — `login | Acesse sua conta`)**:
   - Layout dividido em 2 colunas (`1440px` = painel esquerdo `#102F3A` de `680px` com marca `via`, proposta de valor e 3 benefícios com ícones `directions_car`, `event`, `lock`; painel direito branco `760px` com título `Acesse sua conta`, campos `E-mail` e `Senha` e botão primário `Entrar`).
   - *Divergência registrada*: o protótipo contém botões de demonstração (`Admin`, `Atendente`, `Cliente`), `Simular credenciais inválidas` e `Versão mobile`. Na implementação real, serão substituídos por autenticação real com e-mail/senha, validação de erro real (`401`/`400`) e layout responsivo automático.
2. **Dashboard / Shell Admin e Atendente (`2:32` — `dashboard | Visão geral`)**:
   - Sidebar `#102F3A` com cabeçalho `LOCADORA DE VEÍCULOS` / `ÁREA DE GESTÃO` e links: `Visão geral` (`dashboard`), `Reservas` (`event_note`), `Veículos` (`directions_car`), `Categorias` (`category`), `Clientes` (`groups`), `Usuários e permissões` (`admin_panel_settings` — visível **apenas para `ROLE_ADMIN`**), mais rodapé com `Sair da conta` (`logout`).
   - Cabeçalho com título, subtítulo e botão primário `Nova reserva`; área de conteúdo com cards de resumo/KPIs e lista recente com chips de status e controles de paginação.
   - *Diferença `Admin` vs `Atendente`*: compartilham exatamente o mesmo shell e dashboard; `Atendente` não vê `Usuários e permissões` e acessa `Categorias` apenas em modo de leitura.
3. **Shell Cliente (`2:1127` — `clientcatalog | Encontre seu próximo destino`)**:
   - Reutiliza o **mesmo `AppShellComponent`** (`#102F3A`, `232px`, `topbar 76px`), mudando apenas o subtítulo da seção (`SUA VIAGEM`) e os itens de menu permitidos: `Veículos disponíveis` (`directions_car`) e `Minhas reservas` (`event_note`), além de `Sair da conta`.
   - Conteúdo principal com banner escuro `#102F3A` (`120px`, `border-radius: 16px`), barra de chips de filtro por categoria e grade de cards de veículos disponíveis com ícone/destaque `#EDF5F7`, diária e botão primário para iniciar reserva.
   - *Divergência registrada*: o botão auxiliar `Ir:denied` no protótipo não deve existir como botão fixo em produção; o acesso negado (`403`) será acionado naturalmente por guards/backend em rotas restritas.
