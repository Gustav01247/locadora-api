# API Contract: Categorias (`/api/categorias`)

Endpoints para gerenciamento cadastral (CRUD) das categorias de veículos.

---

## 1. Listar Categorias

- **Método**: `GET`
- **Endpoint**: `/api/categorias`
- **Permissão**: Autenticado (`ROLE_ADMIN`, `ROLE_ATENDENTE`, `ROLE_CLIENTE`)
- **Query Params**: `page` (default 0), `size` (default 20, max 100), `sort` (default `codigo,asc`)

### Response 200 OK
```json
{
  "content": [
    {
      "codigo": 1,
      "nome": "Econômico",
      "valorDiaria": 120.00
    },
    {
      "codigo": 2,
      "nome": "SUV",
      "valorDiaria": 250.00
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 2,
  "totalPages": 1
}
```

---

## 2. Criar Categoria

- **Método**: `POST`
- **Endpoint**: `/api/categorias`
- **Permissão**: `ROLE_ADMIN`

### Request Body (`CategoriaRequestDTO`)
```json
{
  "nome": "Sedan Premium",
  "valorDiaria": 320.00
}
```

### Response 201 Created (`CategoriaResponseDTO`)
```json
{
  "codigo": 3,
  "nome": "Sedan Premium",
  "valorDiaria": 320.00
}
```

---

## 3. Buscar por Código

- **Método**: `GET`
- **Endpoint**: `/api/categorias/{codigo}`
- **Permissão**: Autenticado

### Response 200 OK
```json
{
  "codigo": 1,
  "nome": "Econômico",
  "valorDiaria": 120.00
}
```

### Response 404 Not Found
```json
{
  "timestamp": "2026-11-29T21:00:00Z",
  "status": 404,
  "erro": "Not Found",
  "mensagem": "Categoria com código 99 não encontrada"
}
```

---

## 4. Atualizar Categoria

- **Método**: `PUT`
- **Endpoint**: `/api/categorias/{codigo}`
- **Permissão**: `ROLE_ADMIN`

### Request Body
```json
{
  "nome": "Econômico Plus",
  "valorDiaria": 135.00
}
```

### Response 200 OK
```json
{
  "codigo": 1,
  "nome": "Econômico Plus",
  "valorDiaria": 135.00
}
```

---

## 5. Excluir Categoria

- **Método**: `DELETE`
- **Endpoint**: `/api/categorias/{codigo}`
- **Permissão**: `ROLE_ADMIN`

### Response 204 No Content
*(Sem corpo)*

### Response 409 Conflict (caso possua veículos vinculados)
```json
{
  "timestamp": "2026-11-29T21:00:00Z",
  "status": 409,
  "erro": "Conflict",
  "mensagem": "Não é possível excluir a categoria pois existem veículos associados a ela"
}
```
