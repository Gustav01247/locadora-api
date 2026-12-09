# Quickstart & Validation Guide: Vehicle Rental API

**Feature**: `001-vehicle-rental-api`  
**Date**: 2026-11-29  

Este guia fornece instruções para executar o projeto nos perfis de desenvolvimento (`dev`) e produção (`prod`), além de um fluxo de teste ponta a ponta (E2E) para validação das regras de negócio.

---

## 1. Pré-Requisitos

- **Java Development Kit (JDK)**: Versão 21 ou superior (`java -version`).
- **Maven**: Embutido através do Maven Wrapper (`./mvnw` no Linux/macOS ou `.\mvnw.cmd` no Windows).
- **Docker & Docker Compose**: Para execução do perfil de produção e banco de dados PostgreSQL (`docker compose version`).

---

## 2. Execução Local - Perfil Dev (H2 & Dados Iniciais)

O perfil `dev` utiliza o banco de dados em memória H2 e carrega automaticamente dados fictícios de seed (categorias, veículos, clientes, usuários admin/atendente/cliente).

### Iniciar Aplicação
```bash
# Windows PowerShell
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev

# Linux / macOS
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

### URLs de Acesso Rápido
- **API Base**: `http://localhost:8080/api`
- **Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **OpenAPI Docs**: `http://localhost:8080/v3/api-docs`
- **Console H2**: `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:locadoradb`, Usuário: `sa`, Senha: em branco)

---

## 3. Execução em Produção - Docker Compose (PostgreSQL & Flyway)

O perfil `prod` conecta-se a uma instância do PostgreSQL orquestrada via Docker Compose, com migrações gerenciadas pelo Flyway e validação de schema (`spring.jpa.hibernate.ddl-auto=validate`).

### Subir Infraestrutura
```bash
# Iniciar contêiner do PostgreSQL
docker compose up -d postgres

# Ou subir a aplicação completa e banco via Docker Compose
docker compose up -d
```

### Iniciar Aplicação com Perfil Prod (Standalone)
```bash
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=prod
```

---

## 4. Roteiro de Validação Ponta a Ponta (E2E)

### Passo 1: Autenticação (Obter Token JWT)
Execute uma requisição para obter o token de acesso:

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@locadora.uea.edu.br","senha":"admin123"}'
```
*Resultado Esperado*: HTTP 200 com token JWT no campo `accessToken`. Exporte o token para as requisições seguintes:
`TOKEN="Bearer eyJhbGci..."`.

---

### Passo 2: Consultar Veículos Disponíveis com Filtros
```bash
curl -X GET "http://localhost:8080/api/veiculos?status=DISPONIVEL&page=0&size=20" \
  -H "Authorization: $TOKEN"
```
*Resultado Esperado*: HTTP 200 com lista paginada de veículos disponíveis, ordenados por `codigo ASC`.

---

### Passo 3: Criar uma Reserva (Status PENDENTE)
```bash
curl -X POST http://localhost:8080/api/reservas \
  -H "Authorization: $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "clienteCodigo": 1,
    "veiculoCodigo": 1,
    "dataRetirada": "2026-12-01",
    "dataDevolucao": "2026-12-05"
  }'
```
*Resultado Esperado*: HTTP 201 Created. Reserva gerada com status `PENDENTE` e valor total calculado.

---

### Passo 4: Validar Prevenção de Sobreposição (Tentativa Conflitante)
Tentar criar outra reserva para o mesmo veículo (`veiculoCodigo: 1`) no mesmo período para outro cliente:
```bash
curl -X POST http://localhost:8080/api/reservas \
  -H "Authorization: $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "clienteCodigo": 2,
    "veiculoCodigo": 1,
    "dataRetirada": "2026-12-02",
    "dataDevolucao": "2026-12-04"
  }'
```
*Resultado Esperado*: HTTP 409 Conflict informando indisponibilidade de agenda.

---

### Passo 5: Registrar Pagamento Aprovado
```bash
curl -X POST http://localhost:8080/api/pagamentos \
  -H "Authorization: $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "reservaCodigo": 1,
    "valor": 480.00,
    "formaPagamento": "PIX",
    "codigoTransacao": "PIX-12345678",
    "status": "APROVADO"
  }'
```
*Resultado Esperado*: HTTP 201 Created. Reserva transiciona para status `RESERVADA` e veículo para `RESERVADO`.

---

### Passo 6: Registrar Retirada e Devolução do Veículo
```bash
# Retirada pelo cliente (Atendente ou Admin)
curl -X POST http://localhost:8080/api/reservas/1/retirada \
  -H "Authorization: $TOKEN"
# Resultado: Reserva transiciona para EM_ANDAMENTO e Veículo para EM_USO.

# Devolução pelo cliente
curl -X POST http://localhost:8080/api/reservas/1/devolucao \
  -H "Authorization: $TOKEN"
# Resultado: Reserva transiciona para CONCLUIDA e Veículo volta para DISPONIVEL.
```

---

### Passo 7: Teste de Cancelamento com Justificativa
```bash
# Em uma reserva PENDENTE ou RESERVADA:
curl -X POST http://localhost:8080/api/reservas/2/cancelar \
  -H "Authorization: $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"motivoCancelamento":"Imprevisto pessoal do cliente"}'
```
*Resultado Esperado*: HTTP 200 OK com status `CANCELADA`. Caso tente cancelar sem justificativa: HTTP 400 Bad Request. Caso tente cancelar reserva em andamento ou concluída: HTTP 409 Conflict.
