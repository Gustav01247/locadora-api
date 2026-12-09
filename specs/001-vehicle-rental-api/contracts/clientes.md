# API Contract: Clientes (`/api/clientes`)

Endpoints para consulta e gestão cadastral de clientes com endereço residencial embutido.

---

## 1. Listar / Buscar Clientes

- **Método**: `GET`
- **Endpoint**: `/api/clientes`
- **Permissão**: `ROLE_ADMIN`, `ROLE_ATENDENTE`
- **Query Params**:
  - `termo` (`String`, opcional): Busca por parte do nome (case-insensitive) ou CNH exata
  - `page` (`Integer`, default `0`)
  - `size` (`Integer`, default `20`, max `100`)
  - `sort` (`String`, default `codigo,asc`)

### Response 200 OK
```json
{
  "content": [
    {
      "codigo": 5,
      "nome": "João da Silva",
      "cnh": "12345678900",
      "telefone": "(92) 98111-2233",
      "ativo": true,
      "endereco": {
        "logradouro": "Av. Djalma Batista",
        "numero": "1000",
        "complemento": "Apto 302",
        "bairro": "Chapada",
        "cep": "69050-010",
        "cidade": "Manaus",
        "estado": "AM"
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

## 2. Cadastrar Cliente

- **Método**: `POST`
- **Endpoint**: `/api/clientes`
- **Permissão**: `ROLE_ADMIN`, `ROLE_ATENDENTE`
- **Descrição**: Cria cliente com status `ativo = true` por padrão e validação de CNH única.

### Request Body (`ClienteRequestDTO`)
```json
{
  "nome": "Maria Santos Oliveira",
  "cnh": "98765432100",
  "telefone": "(92) 99222-3344",
  "endereco": {
    "logradouro": "Rua Pará",
    "numero": "250",
    "complemento": null,
    "bairro": "Nossa Senhora das Graças",
    "cep": "69053-070",
    "cidade": "Manaus",
    "estado": "AM"
  }
}
```

### Response 201 Created (`ClienteResponseDTO`)
```json
{
  "codigo": 6,
  "nome": "Maria Santos Oliveira",
  "cnh": "98765432100",
  "telefone": "(92) 99222-3344",
  "ativo": true,
  "endereco": {
    "logradouro": "Rua Pará",
    "numero": "250",
    "complemento": null,
    "bairro": "Nossa Senhora das Graças",
    "cep": "69053-070",
    "cidade": "Manaus",
    "estado": "AM"
  }
}
```

### Response 409 Conflict (CNH Duplicada)
```json
{
  "timestamp": "2026-11-29T21:00:00Z",
  "status": 409,
  "erro": "Conflict",
  "mensagem": "Já existe um cliente cadastrado com a CNH informada"
}
```

---

## 3. Buscar Cliente por Código

- **Método**: `GET`
- **Endpoint**: `/api/clientes/{codigo}`
- **Permissão**: `ROLE_ADMIN`, `ROLE_ATENDENTE` (ou o próprio `ROLE_CLIENTE` vinculado)

---

## 4. Atualizar Dados do Cliente

- **Método**: `PUT`
- **Endpoint**: `/api/clientes/{codigo}`
- **Permissão**: `ROLE_ADMIN`, `ROLE_ATENDENTE`

---

## 5. Ativar / Inativar Cliente

- **Método**: `PATCH`
- **Endpoint**: `/api/clientes/{codigo}/status`
- **Permissão**: `ROLE_ADMIN`, `ROLE_ATENDENTE`

### Request Body
```json
{
  "ativo": false
}
```

### Response 200 OK
```json
{
  "codigo": 6,
  "ativo": false
}
```
