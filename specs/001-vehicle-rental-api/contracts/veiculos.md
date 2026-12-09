# API Contract: Veículos (`/api/veiculos`)

Endpoints para consulta avançada e gerenciamento da frota de veículos.

---

## 1. Listar Veículos com Filtros Dinâmicos e Paginação

- **Método**: `GET`
- **Endpoint**: `/api/veiculos`
- **Permissão**: Autenticado (`ROLE_ADMIN`, `ROLE_ATENDENTE`, `ROLE_CLIENTE`)
- **Query Params**:
  - `categoriaCodigo` (`Long`, opcional): Código da categoria do veículo
  - `status` (`StatusVeiculo`, opcional): `DISPONIVEL`, `RESERVADO`, `EM_USO`, `INATIVO`
  - `modelo` (`String`, opcional): Termo de busca parcial no modelo do veículo
  - `page` (`Integer`, default `0`)
  - `size` (`Integer`, default `20`, max `100`)
  - `sort` (`String`, default `codigo,asc`)

### Response 200 OK
```json
{
  "content": [
    {
      "codigo": 10,
      "placa": "ABC1D23",
      "modelo": "Onix 1.0 Turbo",
      "marca": "Chevrolet",
      "ano": 2024,
      "status": "DISPONIVEL",
      "categoria": {
        "codigo": 1,
        "nome": "Econômico",
        "valorDiaria": 120.00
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

## 2. Cadastrar Veículo

- **Método**: `POST`
- **Endpoint**: `/api/veiculos`
- **Permissão**: `ROLE_ADMIN`

### Request Body (`VeiculoRequestDTO`)
```json
{
  "placa": "XYZ9K88",
  "modelo": "Corolla XEi",
  "marca": "Toyota",
  "ano": 2023,
  "status": "DISPONIVEL",
  "categoriaCodigo": 2
}
```

### Response 201 Created (`VeiculoResponseDTO`)
```json
{
  "codigo": 11,
  "placa": "XYZ9K88",
  "modelo": "Corolla XEi",
  "marca": "Toyota",
  "ano": 2023,
  "status": "DISPONIVEL",
  "categoria": {
    "codigo": 2,
    "nome": "Sedan Premium",
    "valorDiaria": 250.00
  }
}
```

### Response 409 Conflict (Placa Duplicada)
```json
{
  "timestamp": "2026-11-29T21:00:00Z",
  "status": 409,
  "erro": "Conflict",
  "mensagem": "Já existe um veículo cadastrado com a placa informada"
}
```

---

## 3. Buscar Veículo por Código

- **Método**: `GET`
- **Endpoint**: `/api/veiculos/{codigo}`
- **Permissão**: Autenticado

### Response 200 OK / 404 Not Found

---

## 4. Atualizar Veículo

- **Método**: `PUT`
- **Endpoint**: `/api/veiculos/{codigo}`
- **Permissão**: `ROLE_ADMIN`

---

## 5. Alterar Status do Veículo

- **Método**: `PATCH`
- **Endpoint**: `/api/veiculos/{codigo}/status`
- **Permissão**: `ROLE_ADMIN`, `ROLE_ATENDENTE`

### Request Body
```json
{
  "status": "INATIVO"
}
```
