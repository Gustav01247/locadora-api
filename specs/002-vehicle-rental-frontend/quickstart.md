# Quickstart & Validation Guide: Frontend Angular + API (`002-vehicle-rental-frontend`)

Guia de execução e cenários de validação ponta a ponta após a implementação das fases planejadas (consultar [frontend-api-contract.md](./contracts/frontend-api-contract.md) e [data-model.md](./data-model.md) para detalhes de payloads e estados).

---

## 1. Pré-requisitos

- Java 21 (para execução local do backend)
- Node.js `>= 22.12` (ambiente verificado: `v26.13.0` / `npm 11.20.0`)
- Docker Desktop (para validação completa com PostgreSQL + API + Nginx na Fase 5/6)

---

## 2. Execução em Desenvolvimento Local (H2 + Proxy Angular)

1. **Iniciar o backend (`perfil dev`, porta `8080`)**:
   ```powershell
   cd backend
   .\mvnw.cmd spring-boot:run
   ```
   - Swagger UI disponível em `http://localhost:8080/swagger-ui.html`.
   - Usuários de teste (`DevDataLoader`): `admin@locadora.uea.edu.br` (`admin123`), `atendente@locadora.uea.edu.br` (`atendente123`), `cliente@locadora.uea.edu.br` (`cliente123`).

2. **Iniciar o frontend Angular (`porta 4200`, proxy `/api` → `http://localhost:8080`)**:
   ```powershell
   cd frontend
   npm ci
   npm start
   ```
   - Aplicação acessível em `http://localhost:4200`.

3. **Compilação e testes automatizados**:
   ```powershell
   cd backend && .\mvnw.cmd test
   cd frontend && npm run build
   ```

---

## 3. Execução Completa via Docker Compose (PostgreSQL + API + Nginx Frontend)

Na raiz do repositório:
```powershell
docker compose up -d --build
docker compose ps
```
- **Frontend (Nginx + reverse proxy `/api/`)**: `http://localhost:4200` (mesma origem para rotas Angular e chamadas `/api/**`).
- **API Spring Boot (`prod`)**: `http://localhost:8080` (interna em `api:8080` para o Nginx).
- **PostgreSQL 16**: volume persistente `locadora_pgdata` preservado entre reinícios (`docker compose down` sem `-v`).

---

## 4. Cenários de Validação Ponta a Ponta

1. **Autenticação e Sessão em Memória (Fase 1)**:
   - Login inválido exibe erro na tela sem navegar.
   - Login válido com `Admin`, `Atendente` e `Cliente` abre o menu e a rota inicial de cada perfil.
   - Recarregar a página em rota interna (`/reservas`, `/veiculos`) mantém fallback SPA sem 404 do Nginx e exige novo login (token apenas em memória).
   - Logout encerra a sessão e redireciona para `/login`.
2. **Cadastros, Filtros e Bloqueios 409 (Fase 2)**:
   - `Admin` cria/edita categoria; `Atendente` apenas consulta.
   - `Admin`/`Atendente` cadastram cliente com endereço embutido, buscam por nome e por CNH, alternam ativo/inativo (`PATCH`) e validam erro `409` ao duplicar CNH.
   - `Admin`/`Atendente` cadastram veículo, filtram combinando categoria + status + modelo (`AND`) com paginação e validam erro `409` ao duplicar placa ou excluir item com vínculo (item permanece na lista).
   - `Cliente` visualiza somente veículos disponíveis sem ações de gestão.
3. **Ciclo Completo de Reservas e Pagamento (Fase 3)**:
   - Criar reserva (estimativa visível, salva como `PENDENTE` com `valorTotal` oficial) → registrar pagamento `RECUSADO` (permanece `PENDENTE`) → registrar pagamento `APROVADO` (`RESERVADA`) → `Atendente` confirma retirada (`EM_ANDAMENTO`) → registra devolução (`CONCLUIDA`).
   - Validar bloqueios da API: cliente inativo, data de retirada retroativa/inválida e sobreposição de datas.
   - Cancelar reserva `PENDENTE`/`RESERVADA`: bloqueado sem justificativa; concluído com justificativa exibindo `CANCELADA` e `motivoCancelamento`.
   - Combinar filtros de reserva (período, cliente, veículo, status) e trocar de página sem perder seleção; confirmar persistência em nova consulta.
4. **Permissões, Usuários e Conferência Visual (Fases 4 e 6)**:
   - Acessar `/usuarios` e `/clientes` com conta `Cliente` resulta em bloqueio (`403` / `/acesso-negado`), também garantido pela API.
   - `Admin` lista, cria e edita usuários/permissões em `/usuarios`.
   - Conferir responsividade e aderência visual aos frames consultados em [mapa-telas.md](../../../docs/design/mapa-telas.md).
