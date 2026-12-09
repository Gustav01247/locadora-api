# API Contract: Autenticação (`/api/auth`)

## 1. Login e Obtenção de Token JWT

- **Método**: `POST`
- **Endpoint**: `/api/auth/login`
- **Acesso**: Público (`permitAll`)
- **Descrição**: Autentica um usuário por email e senha, retornando um token de acesso JWT com seus papéis de autorização.

### Request Body (`LoginRequestDTO`)
```json
{
  "email": "admin@locadora.uea.edu.br",
  "senha": "admin123"
}
```

### Response 200 OK (`TokenResponseDTO`)
```json
{
  "tipo": "Bearer",
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "expiresInSeconds": 86400,
  "usuario": {
    "codigo": 1,
    "nome": "Administrador do Sistema",
    "email": "admin@locadora.uea.edu.br",
    "permissoes": [
      "ROLE_ADMIN"
    ]
  }
}
```

### Response 400 Bad Request
```json
{
  "timestamp": "2026-11-29T21:00:00Z",
  "status": 400,
  "erro": "Bad Request",
  "mensagem": "Dados de requisição inválidos",
  "detalhes": [
    "email: O email é obrigatório",
    "senha: A senha deve ser informada"
  ]
}
```

### Response 401 Unauthorized
```json
{
  "timestamp": "2026-11-29T21:00:00Z",
  "status": 401,
  "erro": "Unauthorized",
  "mensagem": "Credenciais inválidas"
}
```
