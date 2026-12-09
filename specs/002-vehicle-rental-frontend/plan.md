# Implementation Plan: Interface Web Angular da Locadora de Veículos

**Branch**: `002-vehicle-rental-frontend` | **Date**: 2026-12-02 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/002-vehicle-rental-frontend/spec.md`

## Summary

Construir o frontend web em **Angular 21 LTS** (componentes standalone, Router, Reactive Forms, HttpClient, Angular Material 21 e Material Icons) integrado à API Spring Boot existente no mesmo repositório reorganizado em `backend/` e `frontend/`. A solução reutiliza shell, navegação, listagens filtradas com paginação no servidor, formulários criar/editar, chips de status, linha do tempo de reservas e diálogos para os perfis `ROLE_ADMIN`, `ROLE_ATENDENTE` e `ROLE_CLIENTE`, mantendo o JWT exclusivamente em memória, consumindo `/api` na mesma origem (proxy local em dev e Nginx reverse proxy em produção Docker Compose) e aplicando ajustes mínimos e testados no backend apenas nas lacunas reais de contrato identificadas na inspeção técnica (retirada/devolução, escopo `ROLE_CLIENTE` com vínculo `Usuario ↔ Cliente`, atualização de `status` do veículo e senha opcional na edição de usuário).

## Technical Context

**Language/Version**: TypeScript 5.x / Angular 21 LTS (`@angular/cli@21.2.x`, compatível com Node `v26.13.0` local e `node:22-alpine` no Docker); Backend Java 21 / Spring Boot `4.1.3`.  
**Primary Dependencies**: `@angular/core`, `@angular/router`, `@angular/forms` (Reactive Forms), `@angular/common/http` (`HttpClient`), `@angular/material@21`, `@angular/cdk@21`, `Material Icons` + fonte `Roboto` (conforme Figma). Sem NgRx, Nx ou SSR; dependências travadas em `frontend/package-lock.json`.  
**Storage**: Frontend: token JWT e sessão **somente em memória** (Angular Signals em `AuthService`, sem `localStorage`/`sessionStorage`). Backend: PostgreSQL 16 (`prod`, volume persistente `locadora_pgdata`, Flyway) e H2 em memória (`dev`).  
**Testing**: Frontend: `npm run build` + testes unitários do Angular (serviços/guards/interceptor/componentes críticos) + verificação prática no navegador contra a API real. Backend: JUnit 5 + Spring Boot Test (`.\mvnw.cmd test`) cobrindo todos os ajustes mínimos de contrato.  
**Target Platform**: Navegadores web modernos (desktop e mobile responsivo); implantação via Docker Compose com container Nginx para `frontend`, container Eclipse Temurin 21 para `api` e `postgres:16-alpine` para `db`.  
**Project Type**: Monorepositório web full-stack (`backend/` + `frontend/`) preservando `.git`, `.specify/`, `specs/`, `docs/` e volume PostgreSQL.  
**Performance Goals**: Build de produção Angular limpo sem erros; filtros e paginação delegados integralmente ao servidor (`PageResponse<T>`); resposta interativa fluida sem carregamentos duplicados.  
**Constraints**: Token apenas em memória (recarregar solicita novo login); zero registro de credenciais/tokens em logs; base `/api` na mesma origem (sem hostname Docker no navegador); configurações Spring mantidas exclusivamente em `.properties`; não criar Git dentro de `frontend/`; não adicionar NgRx, Nx ou SSR; não simular gravação nem endpoints fictícios.  
**Scale/Scope**: 6 fases incrementais cobrindo 5 histórias de usuário, 3 perfis (`ROLE_ADMIN`, `ROLE_ATENDENTE`, `ROLE_CLIENTE`), 6 recursos de API (`auth`, `categorias`, `veiculos`, `clientes`, `reservas`/`pagamentos`, `usuarios`) e todos os frames Figma mapeados em `docs/design/mapa-telas.md`.

## Constitution Check

*GATE: Evaluated pre-research and re-verified post-design against `.specify/memory/constitution.md` (v1.0.0).*

| Princípio da Constituição | Status (Pré e Pós-Design) | Conformidade no Plano |
|---|---|---|
| **I. Didactic Layered Architecture & Strict Layer Boundaries** | PASS | Todos os ajustes mínimos no backend (Fases 2, 3 e 4) preservam estritamente `model → repository → service → dto → controller → security`. Nenhuma regra de negócio ou acesso a repositório em controllers. |
| **II. DTO-Driven API Boundaries & Input Validation** | PASS | Novos/ajustados endpoints (`retirada`, `devolucao`, `UsuarioAtualizacaoRequestDTO`, `clienteCodigo` em `TokenResponseDTO`) continuam usando exclusivamente Java `record` DTOs com Bean Validation. |
| **III. Explicit Constructor-Based Dependency Injection** | PASS | Todo código backend novo/ajustado usa `private final` com injeção via construtor / `@RequiredArgsConstructor`; frontend usa `inject()` / construtor tipado. |
| **IV. Selective and Safe Lombok Usage** | PASS | Nenhuma adição de `@Data` em entidades JPA; vínculo opcional `Usuario.cliente` usará `@ManyToOne(fetch = FetchType.LAZY)` sem exposição em `equals`/`hashCode`/`toString`. |
| **V. Exclusive Properties-Based Spring Configuration** | PASS | Toda configuração Spring permanece 100% em `backend/src/main/resources/application*.properties`; nenhum `.yml`/`.yaml` Spring é introduzido (`compose.yaml` é arquivo Docker Compose da raiz). |
| **Infrastructure & Containerization Standards** | PASS | `compose.yaml` na raiz mantém `db` (PostgreSQL 16 + healthcheck + volume `locadora_pgdata`), atualiza build context de `api` para `./backend` e adiciona `frontend` (multi-stage Angular + Nginx reverse proxy `/api/`). |
| **Phased Development & Delivery Gate** | PASS | Execução estritamente dividida nas 6 fases solicitadas com build, verificação prática e parada controlada ao final de cada fase. Nesta etapa (`/speckit-plan`), nenhum arquivo de código é movido ou implementado. |

## Project Structure

### Documentation (this feature)

```text
specs/002-vehicle-rental-frontend/
├── spec.md                              # Especificação funcional aprovada
├── plan.md                              # Este plano técnico
├── research.md                          # Análise de ambiente, API real, lacunas e auditoria Figma MCP
├── data-model.md                        # Modelos TypeScript, enums, validações e transições de estado
├── quickstart.md                        # Guia de execução local/Compose e validação E2E
├── contracts/
│   └── frontend-api-contract.md         # Contratos REST reais, ajustes mínimos de backend e rotas/guards
└── checklists/
    └── requirements.md                  # Checklist de qualidade da especificação

docs/design/
└── mapa-telas.md                        # Mapa consolidado de frames Figma e estratégia de consulta MCP
```

### Source Code (repository root — alvo a partir da Fase 1)

```text
.                                        # Raiz do monorepositório (preserva .git, .specify, specs, docs)
├── compose.yaml                         # Orquestração db + api (./backend) + frontend (./frontend)
├── .env.example                         # Variáveis de ambiente de exemplo (.env no .gitignore)
├── README.md                            # Documentação atualizada de execução local e Docker
├── docs/                                # Referências complementares (tutorial, diagrama, mapa de telas)
├── specs/                               # Especificações 001 (API) e 002 (Frontend)
├── backend/                             # Movimentação na Fase 1 (sem alterar código de negócio na Fase 1)
│   ├── Dockerfile                       # Multi-stage Eclipse Temurin 21 non-root
│   ├── pom.xml
│   ├── mvnw
│   ├── mvnw.cmd
│   ├── .mvn/
│   └── src/
│       ├── main/
│       │   ├── java/br/edu/uea/locadora/
│       │   └── resources/
│       │       ├── application.properties
│       │       ├── application-dev.properties
│       │       ├── application-prod.properties
│       │       └── db/migration/        # V1, V2 e (Fase 3) V3__vincular_usuario_cliente.sql
│       └── test/
└── frontend/                            # Criado na Fase 1 via Angular CLI (--skip-git, standalone)
    ├── Dockerfile                       # Multi-stage Node 22 build + Nginx Alpine (Fase 5)
    ├── nginx.conf                       # Fallback index.html + proxy /api/ -> http://api:8080/api/ (Fase 5)
    ├── proxy.conf.json                  # Proxy local /api -> http://localhost:8080 (Fase 1)
    ├── angular.json
    ├── package.json
    ├── package-lock.json                # Lockfile fixado
    └── src/
        ├── index.html                   # Google Fonts Roboto + Material Icons
        ├── styles.scss                  # Tema Angular Material + tokens visuais Via (#102F3A, #125A70, #F5AD43)
        └── app/
            ├── app.config.ts            # Router, HttpClient + authInterceptor, Animations
            ├── app.routes.ts            # Rotas lazy/standalone com authGuard e roleGuard
            ├── core/
            │   ├── auth/                # AuthService (token em memória), authInterceptor, authGuard, roleGuard
            │   ├── models/              # Interfaces TypeScript e enums (data-model.md)
            │   ├── services/            # Categorias, Veiculos, Clientes, Reservas, Pagamentos, Usuarios
            │   └── utils/               # Extrator ProblemDetail RFC 7807, formatação civil YYYY-MM-DD
            ├── layout/
            │   └── app-shell/           # Shell único responsivo (sidebar #102F3A + topbar) dirigido por roles
            ├── shared/
            │   ├── components/          # StatusChip, ConfirmDialog, StateFeedback, PageHeader, ReservaTimeline
            │   └── directives/          # HasRoleDirective (visibilidade por permissão)
            └── features/
                ├── auth/                # LoginPageComponent
                ├── dashboard/           # DashboardPageComponent (Admin/Atendente)
                ├── categorias/          # CategoriasPageComponent + CategoriaFormDialogComponent
                ├── veiculos/            # VeiculosPageComponent (gestão + modo catálogo Cliente) + VeiculoFormDialogComponent
                ├── clientes/            # ClientesPageComponent + ClienteFormDialogComponent (com endereço embutido)
                ├── reservas/            # ReservasPageComponent, NovaReservaPageComponent, ReservaDetalhePageComponent, PagamentoDialogComponent, CancelamentoDialogComponent
                ├── usuarios/            # UsuariosPageComponent + UsuarioFormDialogComponent (Admin)
                └── acesso-negado/       # AcessoNegadoPageComponent (403)
```

**Structure Decision**: Monorepositório unificado com `backend/` e `frontend/` na raiz do repositório existente, sem `.git` interno em `frontend/`. Na Fase 1, os artefatos Maven da raiz (`pom.xml`, `src/`, `mvnw`, `mvnw.cmd`, `.mvn/` e `Dockerfile`) serão movidos para `backend/` com atualização imediata do contexto de build no `compose.yaml` e validação da compilação/testes da API antes de avançar.

---

## Plano por Fases (6 Fases Alinhadas ao Tutorial)

> **Regra de Consulta Figma MCP**: Os 3 frames estruturais (`2:3584`, `2:32`, `2:1127`) já foram consultados neste planejamento (detalhes em `research.md`). Os demais frames serão consultados sob demanda, **um por vez**, na fase correspondente, conforme cronograma de `docs/design/mapa-telas.md`, reaproveitando o contexto já obtido.

### Fase 1 — Reorganização do Monorepositório, Estrutura Angular, Shell e Login JWT
- Mover `pom.xml`, `src/`, `mvnw`, `mvnw.cmd`, `.mvn/` e `Dockerfile` para `backend/`; atualizar `compose.yaml` (`context: ./backend`) e validar `.\mvnw.cmd test` dentro de `backend/`.
- Gerar projeto Angular 21 LTS em `frontend/` (`--standalone --routing --style=scss --skip-git`), instalar `@angular/material@21`, configurar `Roboto` + `Material Icons` e fixar `package-lock.json`.
- Configurar tema Material e tokens extraídos do Figma (`#102F3A`, `#125A70`, `#254B59`, `#F5AD43`, `#F4F6F8`), `proxy.conf.json` (`/api` → `http://localhost:8080`) e scripts `npm start` / `npm run build`.
- Consultar no MCP Figma os frames complementares da fase (`2:3632`, `2:1070`, `2:899`, `2:1013`).
- Implementar `AuthService` (token exclusivamente em memória via Signals), `authInterceptor` (Bearer somente em `/api`, logout em `401`), `authGuard`, `roleGuard`, `HasRoleDirective`, `LoginPageComponent`, `AppShellComponent`, `DashboardPageComponent` (base), `AcessoNegadoPageComponent` e utilitário de erros `ProblemDetail`.
- **Validação**: `npm run build` em `frontend/` + teste de login inválido, login válido para `Admin`, `Atendente` e `Cliente`, logout e reload exigindo novo login contra a API real.

### Fase 2 — Cadastros: Categorias, Veículos e Clientes (com Endereço Embutido)
- Ajuste mínimo de backend: permitir atualização de `status` em `VeiculoService.atualizar` com teste unitário/integração (`.\mvnw.cmd test`).
- Consultar no MCP Figma (um por vez) os frames da fase listados em `docs/design/mapa-telas.md` (`2:89`, `2:3025`, `2:3042`, `2:3059`, `2:146`, `2:203`, `2:317`, `2:3071`, `2:3135`, `2:374`, `2:416`, `2:458`, `2:3181`, `2:3281`).
- Implementar serviços tipados (`CategoriaService`, `VeiculoService`, `ClienteService`), componentes compartilhados (`StatusChipComponent`, `ConfirmDialogComponent`, `StateFeedbackComponent`, `PageHeaderComponent`) e telas/diálogos reutilizáveis:
  - **Categorias**: CRUD para `ROLE_ADMIN`; somente consulta para `ROLE_ATENDENTE`.
  - **Veículos**: filtros combinados AND (`categoriaCodigo`, `status`, `modelo`), paginação no servidor, chips de status, diálogo criar/editar com erro `409` de placa duplicada e modo catálogo de veículos disponíveis para `ROLE_CLIENTE` (sem ações de gestão).
  - **Clientes**: busca por nome ou CNH, paginação no servidor, formulário único criar/editar com endereço embutido (`logradouro`, `numero`, `complemento`, `bairro`, `cep`, `cidade`, `estado`), ação ativar/inativar via `PATCH /api/clientes/{codigo}/ativo` e tratamento `409` de CNH duplicada.
  - **Exclusões**: diálogo de confirmação obrigatório + tratamento uniforme de `409` preservando registro na lista.
- **Validação**: `npm run build` + gravação e consulta real por recurso contra a API.

### Fase 3 — Reservas, Pagamento e Ciclo de Vida
- Ajustes mínimos de backend com contrato e testes (`.\mvnw.cmd test`, mantendo `.properties`):
  - Expor `POST /api/reservas/{codigo}/retirada` e `POST /api/reservas/{codigo}/devolucao` em `ReservaController` (`ROLE_ADMIN`/`ROLE_ATENDENTE`).
  - Migração Flyway `V3__vincular_usuario_cliente.sql` (`usuario.cliente_codigo`), `clienteCodigo` em `TokenResponseDTO`, vínculo no `DevDataLoader` (+ massa inicial mínima em dev) e enforcement de propriedade para `ROLE_CLIENTE` em reservas e pagamentos (`403` para reservas de terceiros).
- Consultar no MCP Figma (um por vez) os frames da fase listados em `docs/design/mapa-telas.md` (`2:614`, `2:671`, `2:728`, `2:500`, `2:557`, `2:1169`, `2:1211`, `2:785`, `2:1253`, `2:3345`, `2:3385`, `2:3475`, `2:3488`, `2:3427`, `2:3443`).
- Implementar `ReservaService`, `PagamentoService`, `ReservasPageComponent` (filtros AND por período, cliente, veículo e status, paginação preservando filtros e reset para página 0 ao alterar filtros, modo "Minhas reservas" para `ROLE_CLIENTE`), `NovaReservaPageComponent` (datas civis `YYYY-MM-DD` sem deslocamento UTC, estimativa local + `valorTotal` oficial da API, exibição de erros de cliente inativo/datas/sobreposição), `ReservaDetalhePageComponent` + `ReservaTimelineComponent`, `PagamentoDialogComponent` (`PIX`, `CARTAO_CREDITO`, `CARTAO_DEBITO`, recarga pós-`APROVADO`, manutenção `PENDENTE` em `RECUSADO`), retirada/devolução (somente `Admin`/`Atendente`) e `CancelamentoDialogComponent` (motivo obrigatório, apenas `PENDENTE`/`RESERVADA`).
- **Validação**: `.\mvnw.cmd test`, `npm run build` e execução do fluxo completo persistido (`PENDENTE` → pagamento → `RESERVADA` → retirada → `EM_ANDAMENTO` → devolução → `CONCLUIDA`, além de cancelamento e bloqueios).

### Fase 4 — Gestão de Usuários, Conferência Visual e Permissões
- Ajuste mínimo de backend: `UsuarioAtualizacaoRequestDTO` (senha opcional na edição) em `PUT /api/usuarios/{codigo}` + testes.
- Consultar no MCP Figma `2:842` (`users`) e frames mobile de referência (`2:3682`, `2:3704`, `2:3780`, `2:3808`).
- Implementar `UsuarioService`, `UsuariosPageComponent` e `UsuarioFormDialogComponent` (exclusivo `ROLE_ADMIN`) e enriquecer `DashboardPageComponent` com indicadores reais da API.
- Revisar aderência visual no navegador contra o mapa inteiro (`docs/design/mapa-telas.md`), conferir acesso direto a rotas restritas (`401`/`403`), bloqueios `409`, chips de status, labels, acessibilidade por teclado e entregar checklist de fidelidade visual.

### Fase 5 — Docker Multi-Stage, Nginx Reverse Proxy e Compose Integrado
- Criar `frontend/Dockerfile` multi-stage (`node:22-alpine` build + `nginx:alpine`), conferindo o `outputPath` real de `frontend/angular.json`.
- Criar `frontend/nginx.conf` com fallback `try_files $uri $uri/ /index.html;` e proxy reverso `location /api/ { proxy_pass http://api:8080/api/; }`.
- Atualizar `compose.yaml` na raiz acrescentando serviço `frontend` (`127.0.0.1:4200:80`, `depends_on: api`), preservando `db`, volume `locadora_pgdata`, segredos externos e `.properties`.
- **Validação**: build do backend e frontend, `docker compose config`, `docker compose up -d --build` e `docker compose ps` (sem apagar volumes).

### Fase 6 — Verificação Final Ponta a Ponta e Documentação
- Build limpo de backend e frontend, testes automatizados e validação completa no navegador contra a API real (todos os 3 perfis, cadastros, filtros/paginação, ciclo completo de reservas, bloqueios de sobreposição/cliente inativo/403/409, reload de rota interna com fallback SPA e novo login esperado).
- Atualizar `tasks.md` apenas para trabalho concluído mantendo pendências explícitas e atualizar `README.md` curto com comandos, estrutura do monorepositório, porta do frontend, limitações conhecidas e evidências.

## Complexity Tracking

Nenhuma violação da Constituição foi identificada. Todos os ajustes mínimos de backend mantêm estritamente as 6 camadas didáticas, DTOs tipados, injeção por construtor, uso seletivo de Lombok e configuração exclusiva em `.properties`.
