---
description: "Lista de tarefas executáveis em 6 fases para o frontend Angular da Locadora de Veículos"
---

# Tasks: Interface Web Angular da Locadora de Veículos (`002-vehicle-rental-frontend`)

**Input**: `specs/002-vehicle-rental-frontend/{spec.md,plan.md,research.md,data-model.md,contracts/frontend-api-contract.md,quickstart.md}` e `docs/design/mapa-telas.md`  
**Formato**: `- [ ] [ID] [P?] [Story?] Descrição com caminho exato do arquivo`  
**Legenda**: **[P]** paralelizável (arquivos distintos) · **[US1]–[US5]** vínculo com histórias de `spec.md` · Fases divididas explicitamente em **Leitura MCP Figma**, **Implementação** e **Build e Validação Prática**.

---

## Phase 1: Estrutura do Monorepositório, Setup Angular, Shell e Login JWT (`US1` 🎯 MVP)

**História vinculada**: US1 (Autenticação, Sessão e Navegação por Perfil)  
**Frames Figma**: Reutiliza leitura feita no planejamento (`2:3584` login, `2:32` dashboard/shell Admin, `2:1127` shell Cliente) + leitura complementar nesta fase (`2:3632`, `2:1070`, `2:899`, `2:1013`).  
**Critério de teste independente**: Login inválido exibe erro; login válido para Admin, Atendente e Cliente abre o menu e rota inicial corretos; logout retorna a `/login`; recarregar exige novo login.

### Leitura MCP Figma (Fase 1)
- [X] T001 [US1] Consultar no MCP Figma (um por vez, após carregar `figma-design-to-code`) os frames `2:3632` (`loginerror`), `2:1070` (`loading`), `2:899` (`denied`) e `2:1013` (`serviceerror`) e registrar status de leitura em `docs/design/mapa-telas.md`

### Implementação (Fase 1)
- [X] T002 Reorganizar monorepositório movendo `pom.xml`, `src/`, `mvnw`, `mvnw.cmd`, `.mvn/` e `Dockerfile` para `backend/` (preservando `.git`, `.specify/`, `specs/`, `docs/` e `.properties`) e atualizar `build.context: ./backend` em `compose.yaml`
- [X] T003 Gerar projeto Angular 21 LTS standalone em `frontend/` (`--standalone --routing --style=scss --skip-git`), instalar `@angular/material@21` e `@angular/cdk@21`, fixar dependências em `frontend/package-lock.json` e adicionar `frontend/node_modules` e `frontend/dist` em `.gitignore`
- [X] T004 [P] Configurar fontes `Roboto` e `Material Icons` em `frontend/src/index.html`, tema Angular Material + tokens visuais Via (`#102F3A`, `#254B59`, `#125A70`, `#F5AD43`, `#F4F6F8`, `#E7ECF0`, `#172F3B`, `#617582`) em `frontend/src/styles.scss`
- [X] T005 [P] Configurar proxy de desenvolvimento `/api` → `http://localhost:8080` em `frontend/proxy.conf.json` e vincular `npm start` em `frontend/package.json`
- [X] T006 [P] [US1] Criar modelos base (`RoleSistema`, `PageResponse<T>`, `ProblemDetail`, `LoginRequest`, `TokenResponse`, `SessaoUsuario`) em `frontend/src/app/core/models/api.models.ts` e utilitário extrator de erros RFC 7807 em `frontend/src/app/core/utils/problem-detail.util.ts`
- [X] T007 [US1] Implementar `AuthService` (POST `/api/auth/token`, token e sessão somente em memória via Signals, sem storage/log de credenciais, preservação de `ROLE_ADMIN`/`ROLE_ATENDENTE`/`ROLE_CLIENTE`) em `frontend/src/app/core/auth/auth.service.ts`
- [X] T008 [P] [US1] Implementar `authInterceptor` (Bearer somente em `/api/**` exceto `/api/auth/**`; `401` encerra sessão e redireciona `/login`) em `frontend/src/app/core/auth/auth.interceptor.ts`
- [X] T009 [P] [US1] Implementar `authGuard`, `roleGuard` em `frontend/src/app/core/auth/auth.guards.ts` e diretiva `HasRoleDirective` em `frontend/src/app/shared/directives/has-role.directive.ts`
- [X] T010 [US1] Implementar `LoginPageComponent` (formulário reativo `email` e `senha`, erro de autenticação real, sem controles fictícios de demo) em `frontend/src/app/features/auth/login-page.component.ts`
- [X] T011 [US1] Implementar shell único reutilizável `AppShellComponent` (sidebar `#102F3A` `232px` com menu filtrado por role e subtítulo `ÁREA DE GESTÃO`/`SUA VIAGEM`, topbar `76px`, responsivo mobile e logout) em `frontend/src/app/layout/app-shell/app-shell.component.ts`
- [X] T012 [P] [US1] Implementar `DashboardPageComponent` (base operacional para Admin/Atendente) em `frontend/src/app/features/dashboard/dashboard-page.component.ts` e `AcessoNegadoPageComponent` (`403`) em `frontend/src/app/features/acesso-negado/acesso-negado-page.component.ts`
- [X] T013 [US1] Configurar rotas standalone, guards e redirecionamento por perfil em `frontend/src/app/app.routes.ts` e providers (`provideHttpClient(withInterceptors([authInterceptor]))`) em `frontend/src/app/app.config.ts`

### Build e Validação Prática (Fase 1)
- [X] T014 Executar testes do backend (`cd backend && .\mvnw.cmd test`) e build do frontend (`cd frontend && npm run build`) validando saída sem erros
- [X] T015 [US1] Verificação prática contra a API real (`backend` em `:8080` e `frontend` em `:4200`): validar login inválido (erro exibido), login válido Admin/Atendente/Cliente (menu por perfil), logout e recarregamento exigindo novo login

**Checkpoint Fase 1**: Monorepositório organizado, API íntegra e MVP de autenticação/shell funcional. **Parar antes dos cadastros.**

---

## Phase 2: Cadastros — Categorias, Veículos e Clientes (`US2`, consulta catálogo `US3`)

**Histórias vinculadas**: US2 (Gestão de Categorias, Veículos e Clientes) e US3 (Consulta de Veículos Disponíveis pelo Cliente)  
**Frames Figma**: `2:89`, `2:3025`, `2:3042`, `2:3059`, `2:146`, `2:203`, `2:260`, `2:317`, `2:3071`, `2:3104`, `2:3135`, `2:3170`, `2:374`, `2:416`, `2:458`, `2:3181`, `2:3232`, `2:3281`, `2:3334` (+ `2:1127` já lido).  
**Critério de teste independente**: Cadastrar/editar/excluir categoria (Admin) e consultar (Atendente); cadastrar veículo, filtrar por categoria+status+modelo (`AND`) com paginação e validar placa duplicada (`409`); cadastrar cliente com endereço embutido, buscar por nome/CNH, ativar/inativar e validar CNH duplicada/exclusão com vínculo (`409`); Cliente vê apenas veículos disponíveis sem ações de gestão.

### Leitura MCP Figma (Fase 2)
- [X] T016 [US2] Consultar no MCP Figma (um por vez) os frames de Categorias (`2:89`, `2:3025`, `2:3042`, `2:3059`), Veículos (`2:146`, `2:203`, `2:317`, `2:3071`, `2:3135`) e Clientes (`2:374`, `2:416`, `2:458`, `2:3181`, `2:3281`), atualizando o status em `docs/design/mapa-telas.md`

### Implementação (Fase 2)
- [X] T017 [US2] Ajuste mínimo backend (lacuna L3): aplicar `status` quando informado em `backend/src/main/java/br/edu/uea/locadora/service/VeiculoService.java` e adicionar teste em `backend/src/test/java/br/edu/uea/locadora/service/VeiculoServiceTest.java`
- [X] T018 [P] [US2] Criar modelos TypeScript de domínio (`Categoria*`, `Veiculo*`, `StatusVeiculo`, `Cliente*`, `Endereco`, filtros) em `frontend/src/app/core/models/cadastros.models.ts`
- [X] T019 [P] [US2] Criar componentes compartilhados reutilizáveis: `StatusChipComponent`, `ConfirmDialogComponent`, `StateFeedbackComponent` (carregando/vazio/erro) e `PageHeaderComponent` em `frontend/src/app/shared/components/`
- [X] T020 [P] [US2] Implementar serviços tipados `CategoriaService`, `VeiculoService` e `ClienteService` (incluindo `PATCH /api/clientes/{codigo}/ativo`) em `frontend/src/app/core/services/`
- [X] T021 [US2] Implementar `CategoriasPageComponent` (CRUD para `ROLE_ADMIN`, leitura para `ROLE_ATENDENTE`, confirmação + bloqueio `409` preservando item) e diálogo único `CategoriaFormDialogComponent` (`nome` obrigatório, `valorDiaria >= 0.01`) em `frontend/src/app/features/categorias/`
- [X] T022 [US2] Implementar `VeiculosPageComponent` (filtros combinados AND `categoriaCodigo`/`status`/`modelo` + paginação servidor, chips `DISPONIVEL`/`RESERVADO`/`EM_USO`/`INATIVO`, modo catálogo disponíveis para `ROLE_CLIENTE` sem ações de gestão — `US3`) e diálogo único `VeiculoFormDialogComponent` (`placa`, `modelo`, `marca`, `ano >= 1900`, `categoriaCodigo`, `status`, erro `409` placa duplicada) em `frontend/src/app/features/veiculos/`
- [X] T023 [US2] Implementar `ClientesPageComponent` (busca por parte do nome ou CNH, paginação servidor, toggle ativar/inativar via `PATCH`, exclusão com bloqueio `409`) e diálogo único `ClienteFormDialogComponent` com endereço embutido (`logradouro`, `numero`, `complemento` opcional, `bairro`, `cep`, `cidade`, `estado` obrigatórios; erro `409` CNH duplicada) em `frontend/src/app/features/clientes/`

### Build e Validação Prática (Fase 2)
- [X] T024 Executar testes do backend (`cd backend && .\mvnw.cmd test`) e build do frontend (`cd frontend && npm run build`)
- [X] T025 [US2] Verificação prática contra a API real: gravar/editar 1 categoria, 1 veículo (filtrar categoria+status+modelo e testar placa duplicada `409`), 1 cliente com endereço (buscar por nome e CNH, inativar/ativar e testar CNH duplicada `409`), testar exclusão bloqueada (`409`) preservando item e conferir modo catálogo do `Cliente`

**Checkpoint Fase 2**: Todos os cadastros mestres e modo catálogo do Cliente validados contra a API real. **Parar antes de reservas.**

---

## Phase 3: Reservas, Pagamento e Ciclo de Vida (`US3`, `US4`)

**Histórias vinculadas**: US3 (Nova Reserva e Validações) e US4 (Pagamento, Retirada, Devolução, Cancelamento e Filtros de Reservas)  
**Frames Figma**: `2:614`, `2:671`, `2:3886`, `2:728`, `2:500`, `2:557`, `2:1169`, `2:1211`, `2:785`, `2:1253`, `2:3345`, `2:3385`, `2:3475`, `2:3488`, `2:3427`, `2:3443`, `2:3461`, `2:3500`, `2:3510`, `2:3524`.  
**Critério de teste independente**: Criar reserva (`PENDENTE`) → pagar `RECUSADO` (mantém `PENDENTE`) → pagar `APROVADO` (`RESERVADA`) → retirar (`EM_ANDAMENTO`) → devolver (`CONCLUIDA`); testar cliente inativo, datas inválidas, sobreposição, cancelamento com/sem justificativa e filtros AND com paginação preservada; Cliente vê e cria apenas próprias reservas.

### Leitura MCP Figma (Fase 3)
- [X] T026 [US4] Consultar no MCP Figma (um por vez) os frames de Reservas e Pagamentos (`2:614`, `2:671`, `2:728`, `2:500`, `2:557`, `2:1169`, `2:1211`, `2:785`, `2:1253`, `2:3345`, `2:3385`, `2:3475`, `2:3488`, `2:3427`, `2:3443`) e atualizar status em `docs/design/mapa-telas.md`

### Implementação — Ajustes Mínimos de Backend (Fase 3)
- [X] T027 [US4] Ajuste mínimo backend (lacuna L1): expor `POST /api/reservas/{codigo}/retirada` e `POST /api/reservas/{codigo}/devolucao` em `backend/src/main/java/br/edu/uea/locadora/controller/ReservaController.java` (delegando para `ReservaService`, com OpenAPI) preservando regras e `.properties`
- [X] T028 [US3] Ajuste mínimo backend (lacuna L2): criar migração `backend/src/main/resources/db/migration/V3__vincular_usuario_cliente.sql` (`usuario.cliente_codigo` FK nullable), mapear `cliente` lazy em `backend/src/main/java/br/edu/uea/locadora/model/Usuario.java` (sem expor em `equals`/`hashCode`/`toString`), incluir `clienteCodigo` em `TokenResponseDTO`/`JwtService` e vincular `cliente@locadora.uea.edu.br` + massa mínima de dev em `backend/src/main/java/br/edu/uea/locadora/config/DevDataLoader.java`
- [X] T029 [US4] Aplicar escopo de propriedade `ROLE_CLIENTE` em `ReservaController`/`ReservaService`/`PagamentoController` (filtrar `GET /api/reservas` e `POST /api/reservas` pelo próprio `clienteCodigo`; retornar `403` ao acessar/cancelar/pagar reserva de outro cliente) e adicionar testes de integração de retirada, devolução e escopo Cliente em `backend/src/test/java/br/edu/uea/locadora/controller/ReservaCicloIntegracaoTest.java`

### Implementação — Frontend Angular (Fase 3)
- [X] T030 [P] [US3] Criar modelos TypeScript (`Reserva*`, `StatusReserva`, `CancelamentoReservaRequest`, `Pagamento*`, `FormaPagamento`, `StatusPagamento`, `ReservaFiltro`) em `frontend/src/app/core/models/reservas.models.ts` e helper de data civil `YYYY-MM-DD` (sem conversão UTC) em `frontend/src/app/core/utils/date.util.ts`
- [X] T031 [P] [US4] Implementar `ReservaService` (`GET/POST /api/reservas`, `PUT /{codigo}/cancelar` enviando `{ motivo }`, `POST /{codigo}/retirada`, `POST /{codigo}/devolucao`) e `PagamentoService` (`POST /api/reservas/{codigo}/pagamentos`, `GET /api/pagamentos/reserva/{codigo}`) em `frontend/src/app/core/services/`
- [X] T032 [US4] Implementar `ReservasPageComponent` (filtros combinados AND: `dataInicio`, `dataFim`, `clienteCodigo`, `veiculoCodigo`, `status`; reset página 0 ao alterar filtros, preservação ao paginar, limpar restaura consulta; escopo "Minhas reservas" para `ROLE_CLIENTE`) em `frontend/src/app/features/reservas/reservas-page.component.ts`
- [X] T033 [US3] Implementar `NovaReservaPageComponent` (seleção de cliente ativo para Admin/Atendente ou vínculo próprio para Cliente, seleção de veículo, datas `YYYY-MM-DD`, cálculo estimado `dias × valorDiaria` exibindo `valorTotal` oficial da API, exibição de erros de cliente inativo/datas/sobreposição) em `frontend/src/app/features/reservas/nova-reserva-page.component.ts`
- [X] T034 [P] [US4] Implementar `ReservaTimelineComponent` em `frontend/src/app/shared/components/reserva-timeline/reserva-timeline.component.ts`, `PagamentoDialogComponent` (`valor >= 0.01`, `PIX`/`CARTAO_CREDITO`/`CARTAO_DEBITO`, `status`, `codigoTransacao`) em `frontend/src/app/features/reservas/pagamento-dialog.component.ts` e `CancelamentoDialogComponent` (`motivo` obrigatório) em `frontend/src/app/features/reservas/cancelamento-dialog.component.ts`
- [X] T035 [US4] Implementar `ReservaDetalhePageComponent` integrando linha do tempo, lista de pagamentos vinculados, pagamento (recarregando reserva após `APROVADO` → `RESERVADA`; mantendo `PENDENTE` em `RECUSADO`), retirada/devolução (somente `ROLE_ADMIN`/`ROLE_ATENDENTE`) e cancelamento (`PENDENTE`/`RESERVADA`, exibindo `CANCELADA` e `motivoCancelamento`) em `frontend/src/app/features/reservas/reserva-detalhe-page.component.ts`

### Build e Validação Prática (Fase 3)
- [X] T036 Executar testes do backend (`cd backend && .\mvnw.cmd test`) e build do frontend (`cd frontend && npm run build`)
- [X] T037 [US4] Verificação prática contra a API real: executar ciclo completo persistido (`PENDENTE` → pagamento `RECUSADO`/`APROVADO` → `RESERVADA` → retirada → `EM_ANDAMENTO` → devolução → `CONCLUIDA`), testar bloqueios (sobreposição, cliente inativo, datas), cancelamento sem/com justificativa, filtros+paginação e escopo `Cliente`

**Checkpoint Fase 3**: Fluxo completo de locação e regras financeiras/status validados ponta a ponta. **Parar antes da conferência visual/usuários.**

---

## Phase 4: Usuários, Conferência Visual e Permissões (`US5`)

**História vinculada**: US5 (Gestão de Usuários, Permissões e Estados da Interface)  
**Frames Figma**: `2:842` (`users`), frames mobile (`2:3682`, `2:3704`, `2:3780`, `2:3808`) e revisão de fidelidade contra todo o `docs/design/mapa-telas.md`.  
**Critério de teste independente**: Admin lista/cria/edita usuários e permissões; Cliente/Atendente recebem `403` em `/usuarios` e `/clientes` (Cliente) tanto na rota quanto na API; todas as telas exibem estados de carregamento/vazio/erro e fidelidade visual aos frames consultados.

### Leitura MCP Figma (Fase 4)
- [X] T038 [US5] Consultar no MCP Figma (um por vez) os frames `2:842` (`users`) e referências mobile (`2:3682`, `2:3704`, `2:3780`, `2:3808`), completando a matriz de leitura real em `docs/design/mapa-telas.md`

### Implementação (Fase 4)
- [X] T039 [US5] Ajuste mínimo backend (lacuna L6): criar `UsuarioAtualizacaoRequestDTO` (senha opcional com mínimo 6 caracteres apenas se preenchida) em `backend/src/main/java/br/edu/uea/locadora/dto/UsuarioAtualizacaoRequestDTO.java`, aplicar em `UsuarioController.atualizar`/`UsuarioService.atualizar` e cobrir em `UsuarioServiceTest`
- [X] T040 [US5] Implementar `UsuarioService` em `frontend/src/app/core/services/usuario.service.ts`, `UsuariosPageComponent` e `UsuarioFormDialogComponent` (`nome`/`email` máx. 150, `senha` mín. 6 obrigatória na criação e opcional na edição, seleção de permissões `ROLE_ADMIN`/`ROLE_ATENDENTE`/`ROLE_CLIENTE`) em `frontend/src/app/features/usuarios/`
- [X] T041 [US5] Enriquecer `DashboardPageComponent` com indicadores reais carregados da API (totais paginados de veículos/reservas/clientes) e revisar estilos, chips de status, labels, navegação por teclado e responsividade em `frontend/src/styles.scss` e componentes de `frontend/src/app/`

### Build e Validação Prática (Fase 4)
- [X] T042 Executar testes do backend (`cd backend && .\mvnw.cmd test`) e build do frontend (`cd frontend && npm run build`)
- [X] T043 [US5] Verificação prática de perfis, permissões e fidelidade visual no navegador (Admin, Atendente e Cliente, acesso direto a rotas restritas validando `401`/`403` na UI e na API, mensagens `409`, responsividade) e emissão de checklist (frame consultado / fluxo implementado / teste feito ou pendência)

**Checkpoint Fase 4**: Todas as 5 histórias concluídas com conferência visual e segurança por perfil verificadas. **Parar antes do Docker.**

---

## Phase 5: Docker Multi-Stage, Nginx Reverse Proxy e Compose Integrado

**Objetivo**: Empacotar `frontend/` com Dockerfile multi-stage (build Angular + Nginx), configurar reverse proxy `/api/` e fallback SPA, integrando ao `compose.yaml` existente sem apagar volumes.  
**Critério de teste independente**: `docker compose up -d --build` sobe `db`, `api` e `frontend` saudáveis; navegador acessa `http://localhost:4200` chamando `/api` na mesma origem e recarregando rotas internas sem 404.

### Implementação (Fase 5)
- [X] T044 Conferir `outputPath` real em `frontend/angular.json` e criar `frontend/nginx.conf` com fallback `try_files $uri $uri/ /index.html;` e `location /api/ { proxy_pass http://api:8080/api/; }` preservando o prefixo `/api`
- [X] T045 Criar Dockerfile multi-stage (`node:22-alpine` build + `nginx:alpine` copiando o `outputPath` real) em `frontend/Dockerfile` e `frontend/.dockerignore`
- [X] T046 Atualizar `compose.yaml` na raiz adicionando serviço `frontend` (build `./frontend`, porta `127.0.0.1:4200:80`, `depends_on: api`), preservando `db`, volume `locadora_pgdata`, segredos externos e `.properties` em `backend/`

### Build e Validação Prática (Fase 5)
- [X] T047 Executar build do backend (`cd backend && .\mvnw.cmd clean package -DskipTests`), build do frontend (`cd frontend && npm run build`) e validar sintaxe Compose (`docker compose config`)
- [ ] T048 Subir stack completa sem apagar volumes (`docker compose up -d --build && docker compose ps`) e validar acesso a `http://localhost:4200`, proxy `/api/auth/token` na mesma origem e reload de rota interna (`/veiculos`) — **Pendência externa**: `db` e `api` validados em Docker (`v3` + JWT), porém o build do container `frontend` (`npm ci`) segue bloqueado na rede atual porque `registry.npmjs.org` resolve para `10.10.10.1` (`certificate verify failed`).

**Checkpoint Fase 5**: Stack containerizada parcial (`db` + `api` em execução; `frontend` Dockerfile/Nginx criados e validados no `compose config`, aguardando acesso ao `registry.npmjs.org` para build da imagem).

---

## Phase 6: Verificação Final Ponta a Ponta e Documentação

**Objetivo**: Executar bateria final de build, testes automatizados e validação E2E no navegador contra a API real, atualizar status real em `tasks.md` e entregar `README.md` curto e objetivo.

### Validação Final e Documentação (Fase 6)
- [X] T049 Executar suíte completa do backend (`cd backend && .\mvnw.cmd test`) e build de produção do frontend (`cd frontend && npm run build`)
- [X] T050 Executar validação E2E completa no navegador contra a API real seguindo `specs/002-vehicle-rental-frontend/quickstart.md`: login Admin/Atendente/Cliente, CRUD cliente/categoria/veículo, criar reserva → pagar → retirar → devolver, cancelar com justificativa, filtros combinados + paginação, bloqueios (sobreposição, cliente inativo, `403`, `409`), reload de rota interna com fallback SPA e novo login esperado *(executado no navegador contra o bundle de produção servido em `:14200` com proxy `/api` → backend real `:18080`, enquanto `T048` permanece pendente pelo bloqueio ao `registry.npmjs.org`)*
- [X] T051 Atualizar `README.md` na raiz (estrutura `backend/` + `frontend/`, porta do frontend `4200` e da API `8080`, comandos de execução local e Docker Compose, limitações conhecidas e evidências) e conferir marcação exata das tarefas concluídas em `specs/002-vehicle-rental-frontend/tasks.md` (sem incluir segredos, `node_modules` ou `dist`)

---

## Dependencies & Execution Order

- **Ordem das fases**: `Phase 1 (US1 - MVP)` → `Phase 2 (US2 + catálogo US3)` → `Phase 3 (US3 + US4)` → `Phase 4 (US5)` → `Phase 5 (Docker/Nginx)` → `Phase 6 (Validação final/README)`.
- **Regra de parada**: Concluir build e verificação prática ao fim de cada fase antes de iniciar a próxima.
- **Paralelismo interno (`[P]`)**:
  - Fase 1: `T004` + `T005` + `T006` após `T003`; `T008` + `T009` + `T012` em paralelo após `T007`.
  - Fase 2: `T018` + `T019` + `T020` em paralelo após `T016`.
  - Fase 3: `T030` + `T031` em paralelo; `T034` paralelizável com `T032`/`T033`.
- **Escopo MVP sugerido**: Conclusão da **Phase 1** (`T001`–`T015`) entrega monorepositório estruturado, autenticação JWT real em memória, interceptor, guards e shell reutilizável por perfil.
