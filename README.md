# Locadora de Veículos (Via) — Monorepositório Backend + Frontend

Aplicação full-stack de locação de veículos estruturada em monorepositório com API REST **Spring Boot 4 / Java 21** ([backend/](backend/)) e interface web **Angular 21 LTS + Angular Material** ([frontend/](frontend/)).

---

## 📄 Documentação, Relatório e Protótipo

- **Relatório Técnico (PDF hospedado no repositório):** [docs/relatorio-tecnico-locadora-api.pdf](docs/relatorio-tecnico-locadora-api.pdf)
- **Protótipo no Figma:** [Visualizar design no Figma](https://www.figma.com/design/zlpZnNYesqQtGFaMGyLP6t/Sem-t%C3%ADtulo?node-id=0-1&m=dev)
- **Artefatos Spec Kit:** [specs/](specs/) e [.specify/](.specify/)
- **Scripts SQL:** [data.sql](backend/src/main/resources/data.sql) e migrações Flyway em [backend/src/main/resources/db/migration/](backend/src/main/resources/db/migration/)
- **Outros documentos:** [model_diagram.jpg](docs/model_diagram.jpg), [mapa-frames-figma.md](docs/mapa-frames-figma.md) e [insomnia_collection.json](docs/insomnia_collection.json)

---

## 📁 Estrutura do Repositório

```text
locadora-api/
├── backend/              # API Spring Boot, JPA/Hibernate, Flyway (V1..V3), data.sql, Security JWT e testes
│   ├── src/main/resources/db/migration/  # Scripts SQL (V1__criar_tabelas.sql .. V3__vincular_usuario_cliente.sql)
│   └── Dockerfile        # Build multi-stage JDK 21 -> JRE Alpine non-root
├── frontend/             # SPA Angular standalone, Angular Material e proxy /api
│   ├── nginx.conf        # Reverse proxy /api/ -> api:8080 e fallback SPA index.html
│   └── Dockerfile        # Build Node 22 Alpine -> Nginx Alpine
├── specs/                # Especificações Spec Kit (001-vehicle-rental-api, 002-vehicle-rental-frontend)
├── docs/                 # Relatório técnico em PDF, diagramas, mapa Figma e coleção Insomnia
└── compose.yaml          # Orquestração PostgreSQL (db) + API (api) + Nginx (frontend)
```

---

## ✅ Pré-requisitos

- **Execução local (`perfil dev`):**
  - **Java 21 LTS** (ou uso direto do Maven Wrapper `./mvnw` / `.\mvnw.cmd`)
  - **Node.js 22+** e **npm**
- **Execução com Docker (`perfil prod`):**
  - **Docker** e **Docker Compose** (`docker compose`)

---

## 🔐 Perfis, Credenciais e Endereços (`perfil dev`)

Autenticação stateless JWT (`HS256`, expiração de 15 minutos, claim `roles`), mantida **exclusivamente em memória** no frontend (recarregar a página exige novo login). Novos clientes também podem realizar autocadastro pela rota `/cadastro`.

| Perfil | E-mail (`dev`) | Senha | Escopo principal |
|---|---|---|---|
| **Admin** | `admin@gmail.com` | `admin123` | Acesso irrestrito, incluindo `/api/usuarios`, `/api/categorias` e métricas financeiras |
| **Atendente** | `atendente@gmail.com` | `atendente123` | Consulta categorias e agências; gerencia veículos, clientes, reservas, vistorias e métricas |
| **Cliente** | `cliente@gmail.com` | `cliente123` | Consulta catálogo disponível, favoritos e cria/paga/cancela apenas as próprias reservas |

### Endereços Principais (`dev`)

- **Frontend Angular:** `http://localhost:4200`
- **Swagger UI (OpenAPI):** `http://localhost:8080/swagger-ui.html`
- **API REST:** `http://localhost:8080/api`
- **H2 Console:** `http://localhost:8080/h2-console` (JDBC: `jdbc:h2:mem:locadoradb`)

---

## 🚀 Como Executar

### 1. Desenvolvimento Local (`H2` em memória + Proxy `/api`)

- **Backend (porta padrão `8080`)**:
  ```powershell
  cd backend
  .\mvnw.cmd spring-boot:run
  ```
  Swagger UI (`dev`): `http://localhost:8080/swagger-ui.html`.

- **Frontend Angular (porta padrão `4200`, proxy em [proxy.conf.json](frontend/proxy.conf.json))**:
  ```powershell
  cd frontend
  npm ci
  npm start
  ```
  Acesso no navegador: `http://localhost:4200`.

### 2. Produção com Docker Compose (`PostgreSQL 16` + `API` + `Frontend Nginx`)

Portas padrão: **Frontend `4200`** (`http://localhost:4200`, mesma origem para chamadas `/api/`) e **API `8080`** (`http://localhost:8080`), configuráveis via `FRONTEND_PORT` e `API_PORT`:

```powershell
# Opcional: copie .env.example para .env e ajuste segredos externos (JWT_SECRET, DB_PASSWORD, ADMIN_BOOTSTRAP_*)
docker compose up -d --build
docker compose ps
```

> Em caso de conflito local nas portas padrão (ex.: outro projeto em `8080`/`4200`), use `$env:API_PORT="8081"; $env:FRONTEND_PORT="4201"; docker compose up -d --build`. Nunca use `docker compose down -v` se quiser preservar o volume `locadora_pgdata`.

---

## 🧪 Comandos de Build e Testes

```powershell
# Testes automatizados do backend
cd backend && .\mvnw.cmd test

# Empacotamento do backend (sem testes)
cd backend && .\mvnw.cmd clean package -DskipTests

# Build de produção do frontend
cd frontend && npm run build
```

---

## ⚠️ Limitações Conhecidas

1. **Sessão em memória**: o token JWT não é salvo em `localStorage`/`sessionStorage`; recarregar qualquer rota interna aciona o fallback SPA e redireciona para `/login`.
2. **Política local de App Control no Windows (`ng serve` / `ng test`)**: neste host, o executável nativo `rollup.win32-x64-msvc.node` é bloqueado pelo Windows Application Control durante `ng serve`; o build de produção (`npm run build` / `esbuild`) funciona normalmente e pode ser servido localmente via servidor estático + proxy `/api` ou via Nginx no Docker.
3. **Container `frontend` no Docker (`T048` pendente)**: na rede local atual (`pfueaitacoatiara.uea.edu.br`), `registry.npmjs.org` resolve para `10.10.10.1`, interrompendo `npm ci` dentro do estágio `node:22-alpine` com falha de certificado TLS. Os serviços `locadora-db` e `locadora-api` (com migração Flyway `v3`) sobem e respondem normalmente em Docker.

---

## ✅ Evidências de Verificação (Fase 6)

- **Backend (`cd backend && .\mvnw.cmd test`)**: `Tests run: 36, Failures: 0, Errors: 0, Skipped: 0` (`BUILD SUCCESS`).
- **Frontend (`cd frontend && npm run build`)**: build concluído com código `0` e `0` avisos (`Initial total: 314.03 kB`, saída `frontend/dist/frontend/browser`).
- **E2E no navegador contra API real (`http://127.0.0.1:14200` → backend `dev` `:18080`)**:
  - Login inválido (`401` em `/login`) e logins reais de `Admin`, `Atendente` e `Cliente`.
  - CRUD completo e bloqueios `409`: categoria (`Executivo E2E`), veículo (`E2E9A01`, placa duplicada `409`, filtros combinados AND, exclusão bloqueada de categoria vinculada preservando item) e cliente (`Carlos E2E`, endereço embutido, busca por nome/CNH, CNH duplicada `409`, ativar/inativar).
  - Ciclo completo de reserva: bloqueio por cliente inativo (`409`), criação (`PENDENTE`), pagamento `RECUSADO` (permanece `PENDENTE`), pagamento `APROVADO` (`RESERVADA`), bloqueio de nova reserva sobreposta (`409`), retirada (`EM_ANDAMENTO`) e devolução (`CONCLUIDA`) como `Atendente`, cancelamento sem justificativa bloqueado e com justificativa (`CANCELADA` + `motivoCancelamento`), filtros combinados + limpar filtros, catálogo e `Minhas reservas` no perfil `Cliente`, além de reload de rota interna (`/reservas`) retornando `200` via fallback SPA e exigindo novo login em `/login`.
- **Docker Compose ativo (`db` + `api` em `127.0.0.1:8081`)**: `locadora-db` saudável (`postgres:16-alpine`), `locadora-api` migrada via Flyway para `v3` com login JWT e consulta de veículos verificados; `docker compose config` validado com `db`, `api` e `frontend`.
