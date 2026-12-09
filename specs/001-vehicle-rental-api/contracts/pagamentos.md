# API Contract: Pagamentos (`/api/pagamentos`)

Endpoints para processamento e consulta de pagamentos de reservas.

---

## 1. Registrar Pagamento

- **Método**: `POST`
- **Endpoint**: `/api/pagamentos`
- **Permissão**: `ROLE_ADMIN`, `ROLE_ATENDENTE`, `ROLE_CLIENTE`
- **Regras Validadas**:
  - `valor > 0`.
  - `formaPagamento`: `PIX`, `CARTAO_CREDITO`, `CARTAO_DEBITO`.
  - Reserva vinculada deve existir e estar com status `PENDENTE`.
  - Se status for `APROVADO`, a reserva transiciona para `RESERVADA` e o veículo para `RESERVADO`.

### Request Body (`PagamentoRequestDTO`)
```json
{
  "reservaCodigo": 100,
  "valor": 480.00,
  "formaPagamento": "PIX",
  "codigoTransacao": "TX-9988771122",
  "status": "APROVADO"
}
```

### Response 201 Created (`PagamentoResponseDTO`)
```json
{
  "codigo": 50,
  "dataPagamento": "2026-11-29",
  "valor": 480.00,
  "formaPagamento": "PIX",
  "status": "APROVADO",
  "codigoTransacao": "TX-9988771122",
  "reserva": {
    "codigo": 100,
    "status": "RESERVADA"
  }
}
```

### Response 409 Conflict (Reserva não pendente ou valor inconsistente)
```json
{
  "timestamp": "2026-11-29T21:00:00Z",
  "status": 409,
  "erro": "Conflict",
  "mensagem": "Pagamento não permitido: a reserva não está com status PENDENTE"
}
```

---

## 2. Buscar Pagamento por Código

- **Método**: `GET`
- **Endpoint**: `/api/pagamentos/{codigo}`
- **Permissão**: `ROLE_ADMIN`, `ROLE_ATENDENTE` (ou o cliente titular da reserva)

---

## 3. Listar Pagamentos de uma Reserva

- **Método**: `GET`
- **Endpoint**: `/api/pagamentos/reserva/{reservaCodigo}`
- **Permissão**: `ROLE_ADMIN`, `ROLE_ATENDENTE` (ou o titular da reserva)

### Response 200 OK
```json
[
  {
    "codigo": 50,
    "dataPagamento": "2026-11-29",
    "valor": 480.00,
    "formaPagamento": "PIX",
    "status": "APROVADO",
    "codigoTransacao": "TX-9988771122"
  }
]
```
