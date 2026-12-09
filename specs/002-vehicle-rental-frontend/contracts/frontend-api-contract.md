# Frontend ↔ API Integration Contract (`002-vehicle-rental-frontend`)

**Base URL no frontend**: `/api` (proxy local → `http://localhost:8080`, Nginx produção → `http://api:8080/api/`).  
**Autenticação**: Header `Authorization: Bearer <accessToken>` anexado pelo `authInterceptor` em todas as rotas `/api/**`, exceto `POST /api/auth/token`.

---

## 1. Endpoints Reais da API Consumidos pelo Frontend

### 1.1 Autenticação (`/api/auth`)
| Método | Rota | Acesso | Corpo / Parâmetros | Resposta |
|---|---|---|---|---|
| `POST` | `/api/auth/token` | Público | `LoginRequest` (`{ email, senha }`) | `200 OK` (`TokenResponse`) / `400` / `401` |

### 1.2 Categorias (`/api/categorias`)
| Método | Rota | Acesso Real (`SecurityConfig`) | Parâmetros / Corpo | Resposta |
|---|---|---|---|---|
| `GET` | `/api/categorias` | `ADMIN`, `ATENDENTE`, `CLIENTE` | `?page=0&size=20` | `200 OK` (`PageResponse<CategoriaResponse>`) |
| `GET` | `/api/categorias/{codigo}` | `ADMIN`, `ATENDENTE`, `CLIENTE` | — | `200 OK` (`CategoriaResponse`) / `404` |
| `POST` | `/api/categorias` | `ADMIN` | `CategoriaRequest` | `201 Created` / `400` / `403` |
| `PUT` | `/api/categorias/{codigo}` | `ADMIN` | `CategoriaRequest` | `200 OK` / `400` / `403` / `404` |
| `DELETE` | `/api/categorias/{codigo}` | `ADMIN` | — | `204 No Content` / `403` / `404` / `409` (vínculo) |

### 1.3 Veículos (`/api/veiculos`)
| Método | Rota | Acesso Real (`SecurityConfig`) | Parâmetros / Corpo | Resposta |
|---|---|---|---|---|
| `GET` | `/api/veiculos` | `ADMIN`, `ATENDENTE`, `CLIENTE` | `?categoriaCodigo=&status=&modelo=&page=0&size=20` | `200 OK` (`PageResponse<VeiculoResponse>`) |
| `GET` | `/api/veiculos/{codigo}` | `ADMIN`, `ATENDENTE`, `CLIENTE` | — | `200 OK` / `404` |
| `POST` | `/api/veiculos` | `ADMIN`, `ATENDENTE` | `VeiculoRequest` | `201 Created` / `400` / `403` / `404` / `409` (placa) |
| `PUT` | `/api/veiculos/{codigo}` | `ADMIN`, `ATENDENTE` | `VeiculoRequest` | `200 OK` / `400` / `403` / `404` / `409` |
| `DELETE` | `/api/veiculos/{codigo}` | `ADMIN`, `ATENDENTE` | — | `204 No Content` / `403` / `404` / `409` (vínculo) |

### 1.4 Clientes (`/api/clientes`)
| Método | Rota | Acesso Real (`SecurityConfig`) | Parâmetros / Corpo | Resposta |
|---|---|---|---|---|
| `GET` | `/api/clientes` | `ADMIN`, `ATENDENTE` | `?nome=&cnh=&page=0&size=20` | `200 OK` (`PageResponse<ClienteResponse>`) / `403` |
| `GET` | `/api/clientes/{codigo}` | `ADMIN`, `ATENDENTE` | — | `200 OK` / `403` / `404` |
| `POST` | `/api/clientes` | `ADMIN`, `ATENDENTE` | `ClienteRequest` | `201 Created` / `400` / `403` / `409` (CNH) |
| `PUT` | `/api/clientes/{codigo}` | `ADMIN`, `ATENDENTE` | `ClienteRequest` | `200 OK` / `400` / `403` / `404` / `409` |
| `PATCH` | `/api/clientes/{codigo}/ativo` | `ADMIN`, `ATENDENTE` | `ClienteAtivoRequest` (`{ ativo }`) | `200 OK` / `400` / `403` / `404` |
| `DELETE` | `/api/clientes/{codigo}` | `ADMIN`, `ATENDENTE` | — | `204 No Content` / `403` / `404` / `409` (vínculo) |

### 1.5 Reservas e Pagamentos (`/api/reservas`, `/api/pagamentos`)
| Método | Rota | Acesso Real | Parâmetros / Corpo | Resposta |
|---|---|---|---|---|
| `GET` | `/api/reservas` | `ADMIN`, `ATENDENTE`, `CLIENTE` (escopo próprio na Fase 3) | `?dataInicio=&dataFim=&clienteCodigo=&veiculoCodigo=&status=&page=0&size=20` | `200 OK` (`PageResponse<ReservaResponse>`) |
| `GET` | `/api/reservas/{codigo}` | `ADMIN`, `ATENDENTE`, `CLIENTE` (própria) | — | `200 OK` / `403` / `404` |
| `POST` | `/api/reservas` | `ADMIN`, `ATENDENTE`, `CLIENTE` | `ReservaRequest` | `201 Created` / `400` / `404` / `409` |
| `PUT` | `/api/reservas/{codigo}/cancelar` | `ADMIN`, `ATENDENTE`, `CLIENTE` (própria) | `CancelamentoReservaRequest` (`{ motivo }`) | `200 OK` / `400` / `403` / `404` / `409` |
| `POST` | `/api/reservas/{codigo}/pagamentos` | `ADMIN`, `ATENDENTE`, `CLIENTE` (própria) | `PagamentoRequest` | `201 Created` (`PagamentoResponse`) / `400` / `403` / `404` / `409` |
| `GET` | `/api/pagamentos/reserva/{reservaCodigo}` | `ADMIN`, `ATENDENTE`, `CLIENTE` (própria) | — | `200 OK` (`PagamentoResponse[]`) / `404` |
| `POST` | `/api/reservas/{codigo}/retirada` *(Ajuste Fase 3)* | `ADMIN`, `ATENDENTE` | — | `200 OK` (`ReservaResponse`) / `403` / `404` / `409` |
| `POST` | `/api/reservas/{codigo}/devolucao` *(Ajuste Fase 3)* | `ADMIN`, `ATENDENTE` | — | `200 OK` (`ReservaResponse`) / `403` / `404` / `409` |

### 1.6 Usuários (`/api/usuarios`)
| Método | Rota | Acesso Real (`SecurityConfig`) | Parâmetros / Corpo | Resposta |
|---|---|---|---|---|
| `GET` | `/api/usuarios` | `ADMIN` | `?page=0&size=20` | `200 OK` (`PageResponse<UsuarioResponse>`) / `403` |
| `GET` | `/api/usuarios/{codigo}` | `ADMIN` | — | `200 OK` / `403` / `404` |
| `POST` | `/api/usuarios` | `ADMIN` | `UsuarioRequest` | `201 Created` / `400` / `403` / `409` (e-mail) |
| `PUT` | `/api/usuarios/{codigo}` | `ADMIN` | `UsuarioAtualizacaoRequest` *(Ajuste Fase 4)* | `200 OK` / `400` / `403` / `404` / `409` |
| `DELETE` | `/api/usuarios/{codigo}` | `ADMIN` | — | `204 No Content` / `403` / `404` |

---

## 2. Ajustes Mínimos de Backend Planejados (Preservando Regras e `.properties`)

1. **Fase 2 — `VeiculoService.atualizar`**: atualizar `status` quando informado em `PUT /api/veiculos/{codigo}`, com teste unitário/integração.
2. **Fase 3 — Retirada e Devolução em `ReservaController`**: expor `POST /api/reservas/{codigo}/retirada` e `POST /api/reservas/{codigo}/devolucao` delegando aos métodos já existentes `ReservaService.registrarRetirada` e `ReservaService.registrarDevolucao`, com Swagger e testes (incluindo `403` para `ROLE_CLIENTE`).
3. **Fase 3 — Escopo `ROLE_CLIENTE` e vínculo `Usuario ↔ Cliente`**:
   - Migração Flyway `V3__vincular_usuario_cliente.sql` adicionando `cliente_codigo` (FK nullable para `cliente`) em `usuario`.
   - `TokenResponseDTO` retorna `clienteCodigo` (nullable) para o cliente autenticado.
   - `ReservaController` / `ReservaService` aplicam escopo automático para `ROLE_CLIENTE`: `GET /api/reservas` filtra pelo próprio `clienteCodigo`; `POST /api/reservas` usa o próprio `clienteCodigo`; `GET /{codigo}`, `PUT /{codigo}/cancelar`, `POST /{codigo}/pagamentos` e `GET /api/pagamentos/reserva/{codigo}` retornam `403` caso a reserva pertença a outro cliente.
   - `DevDataLoader` vincula `cliente@locadora.uea.edu.br` a um cliente ativo de demonstração e semeia categorias/veículos básicos no perfil `dev`.
4. **Fase 4 — Edição de Usuário com senha opcional**: `UsuarioAtualizacaoRequestDTO` em `PUT /api/usuarios/{codigo}` preservando a senha existente quando omitida/em branco, com teste.

---

## 3. Contrato de Rotas e Guards do Frontend Angular

| Rota Angular | Componente | Guard / Roles Permitidas | Observação |
|---|---|---|---|
| `/login` | `LoginPageComponent` | Público | Redireciona para home do perfil se já autenticado |
| `/dashboard` | `DashboardPageComponent` | `authGuard`, `roleGuard(['ROLE_ADMIN', 'ROLE_ATENDENTE'])` | Visão geral operacional |
| `/categorias` | `CategoriasPageComponent` | `authGuard`, `roleGuard(['ROLE_ADMIN', 'ROLE_ATENDENTE'])` | Somente leitura para `ROLE_ATENDENTE`; CRUD completo para `ROLE_ADMIN` |
| `/veiculos` | `VeiculosPageComponent` | `authGuard`, `roleGuard(['ROLE_ADMIN', 'ROLE_ATENDENTE', 'ROLE_CLIENTE'])` | Modo gestão para Admin/Atendente; modo catálogo disponíveis para `ROLE_CLIENTE` |
| `/clientes` | `ClientesPageComponent` | `authGuard`, `roleGuard(['ROLE_ADMIN', 'ROLE_ATENDENTE'])` | Bloqueado (`403` / `/acesso-negado`) para `ROLE_CLIENTE` |
| `/reservas` | `ReservasPageComponent` | `authGuard`, `roleGuard(['ROLE_ADMIN', 'ROLE_ATENDENTE', 'ROLE_CLIENTE'])` | Lista filtrada (Admin/Atendente) ou "Minhas reservas" (`ROLE_CLIENTE`) |
| `/reservas/nova` | `NovaReservaPageComponent` | `authGuard`, `roleGuard(['ROLE_ADMIN', 'ROLE_ATENDENTE', 'ROLE_CLIENTE'])` | Seleção de cliente oculta para `ROLE_CLIENTE` (usa vínculo próprio) |
| `/reservas/:codigo` | `ReservaDetalhePageComponent` | `authGuard`, `roleGuard(['ROLE_ADMIN', 'ROLE_ATENDENTE', 'ROLE_CLIENTE'])` | Retirada/devolução visíveis apenas para Admin/Atendente |
| `/usuarios` | `UsuariosPageComponent` | `authGuard`, `roleGuard(['ROLE_ADMIN'])` | Exclusivo `ROLE_ADMIN` |
| `/acesso-negado` | `AcessoNegadoPageComponent` | `authGuard` | Exibe tela de bloqueio `403` |
| `""` / `**` | Redirecionamento | Dinâmico por perfil | Sem sessão → `/login`; Admin/Atendente → `/dashboard`; Cliente → `/veiculos` |
