# API Contract: Reservas (`/api/reservas`)

Endpoints para criação, filtragem combinada, ciclo de vida e cancelamento de reservas.

---

## 1. Listar Reservas com Filtros Combinados (AND) e Paginação

- **Método**: `GET`
- **Endpoint**: `/api/reservas`
- **Permissão**: `ROLE_ADMIN`, `ROLE_ATENDENTE` (clientes listam apenas as suas reservas)
- **Query Params**:
  - `dataRetiradaInicio` (`LocalDate`, formato `yyyy-MM-dd`, opcional)
  - `dataRetiradaFim` (`LocalDate`, formato `yyyy-MM-dd`, opcional)
  - `clienteCodigo` (`Long`, opcional)
  - `veiculoCodigo` (`Long`, opcional)
  - `status` (`StatusReserva`, opcional): `PENDENTE`, `RESERVADA`, `EM_ANDAMENTO`, `CONCLUIDA`, `CANCELADA`
  - `page` (`Integer`, default `0`)
  - `size` (`Integer`, default `20`, max `100`)
  - `sort` (`String`, default `codigo,asc`)

### Response 200 OK
```json
{
  "content": [
    {
      "codigo": 100,
      "dataReserva": "2026-11-29",
      "dataRetirada": "2026-12-01",
      "dataDevolucao": "2026-12-05",
      "valorTotal": 480.00,
      "motivoCancelamento": null,
      "status": "RESERVADA",
      "cliente": {
        "codigo": 5,
        "nome": "João da Silva",
        "cnh": "12345678900"
      },
      "veiculo": {
        "codigo": 10,
        "placa": "ABC1D23",
        "modelo": "Onix 1.0 Turbo",
        "marca": "Chevrolet"
      }
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1
}
```

---

## 2. Criar Reserva

- **Método**: `POST`
- **Endpoint**: `/api/reservas`
- **Permissão**: `ROLE_ADMIN`, `ROLE_ATENDENTE`, `ROLE_CLIENTE`
- **Regras Validadas**:
  - Cliente deve estar ativo (`ativo == true`).
  - `dataRetirada >= hoje` e `dataRetirada < dataDevolucao`.
  - Sem sobreposição com reservas confirmadas (`RESERVADA`) ou em andamento (`EM_ANDAMENTO`) para o mesmo veículo.
  - Status inicial é sempre gerado como `PENDENTE`.

### Request Body (`ReservaRequestDTO`)
```json
{
  "clienteCodigo": 5,
  "veiculoCodigo": 10,
  "dataRetirada": "2026-12-01",
  "dataDevolucao": "2026-12-05"
}
```

### Response 201 Created (`ReservaResponseDTO`)
```json
{
  "codigo": 100,
  "dataReserva": "2026-11-29",
  "dataRetirada": "2026-12-01",
  "dataDevolucao": "2026-12-05",
  "valorTotal": 480.00,
  "motivoCancelamento": null,
  "status": "PENDENTE",
  "cliente": {
    "codigo": 5,
    "nome": "João da Silva"
  },
  "veiculo": {
    "codigo": 10,
    "placa": "ABC1D23",
    "modelo": "Onix 1.0 Turbo"
  }
}
```

### Response 409 Conflict (Sobreposição de Datas ou Cliente Inativo)
```json
{
  "timestamp": "2026-11-29T21:00:00Z",
  "status": 409,
  "erro": "Conflict",
  "mensagem": "O veículo selecionado já possui reserva confirmada para o período solicitado"
}
```

---

## 3. Registrar Retirada do Veículo

- **Método**: `POST`
- **Endpoint**: `/api/reservas/{codigo}/retirada`
- **Permissão**: `ROLE_ADMIN`, `ROLE_ATENDENTE`
- **Efeito**: Reserva muda para `EM_ANDAMENTO`; Veículo muda para `EM_USO`.

### Response 200 OK
```json
{
  "codigo": 100,
  "status": "EM_ANDAMENTO"
}
```

---

## 4. Registrar Devolução do Veículo

- **Método**: `POST`
- **Endpoint**: `/api/reservas/{codigo}/devolucao`
- **Permissão**: `ROLE_ADMIN`, `ROLE_ATENDENTE`
- **Efeito**: Reserva muda para `CONCLUIDA`; Veículo volta para `DISPONIVEL`.

### Response 200 OK
```json
{
  "codigo": 100,
  "status": "CONCLUIDA"
}
```

---

## 5. Cancelar Reserva

- **Método**: `POST`
- **Endpoint**: `/api/reservas/{codigo}/cancelar`
- **Permissão**: `ROLE_ADMIN`, `ROLE_ATENDENTE`, `ROLE_CLIENTE` (próprio titular)
- **Regras Validadas**: Permitido apenas se reserva estiver em `PENDENTE` ou `RESERVADA`. Campo `motivoCancelamento` é obrigatório.

### Request Body (`CancelamentoReservaDTO`)
```json
{
  "motivoCancelamento": "Viagem remarcada para o próximo mês"
}
```

### Response 200 OK
```json
{
  "codigo": 100,
  "status": "CANCELADA",
  "motivoCancelamento": "Viagem remarcada para o próximo mês"
}
```

### Response 409 Conflict (Status não elegível)
```json
{
  "timestamp": "2026-11-29T21:00:00Z",
  "status": 409,
  "erro": "Conflict",
  "mensagem": "Apenas reservas com status PENDENTE ou RESERVADA podem ser canceladas"
}
```
