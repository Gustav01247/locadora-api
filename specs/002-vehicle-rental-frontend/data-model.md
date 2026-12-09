# Data Model: Frontend Angular (`002-vehicle-rental-frontend`)

**Data**: 2026-12-02  
**Referência**: Contratos reais inspecionados nos DTOs Java (`src/main/java/br/edu/uea/locadora/dto/`) e diagrama `docs/model_diagram.jpg`.

---

## 1. Enumerações de Domínio (Valores Exatos da API)

```text
RoleSistema     = 'ROLE_ADMIN' | 'ROLE_ATENDENTE' | 'ROLE_CLIENTE'
StatusVeiculo   = 'DISPONIVEL' | 'RESERVADO' | 'EM_USO' | 'INATIVO'
StatusReserva   = 'PENDENTE' | 'RESERVADA' | 'EM_ANDAMENTO' | 'CONCLUIDA' | 'CANCELADA'
FormaPagamento  = 'PIX' | 'CARTAO_CREDITO' | 'CARTAO_DEBITO'
StatusPagamento = 'PENDENTE' | 'APROVADO' | 'RECUSADO'
```

---

## 2. Modelos Compartilhados (Paginação, Erro e Sessão)

### `PageResponse<T>`
Espelha `br.edu.uea.locadora.dto.PageResponse`:
- `conteudo: T[]`
- `numero: number` (índice da página, base 0)
- `tamanho: number` (tamanho da página, máx. 100)
- `totalElementos: number`
- `totalPaginas: number`

### `ProblemDetail` (RFC 7807)
Espelha `GlobalExceptionHandler` e `SecurityConfig`:
- `type?: string`
- `title?: string`
- `status: number` (`400`, `401`, `403`, `404`, `409`, `500`)
- `detail?: string`
- `instance?: string`
- `timestamp?: string`
- `erros?: Record<string, string>` (mapa campo → mensagem de validação em `400`)

### `SessaoUsuario` (Estado em Memória — `AuthService`)
Derivado de `TokenResponseDTO`:
- `tipo: 'Bearer'`
- `accessToken: string` (mantido apenas em memória, nunca persistido em storage)
- `expiresInSeconds: number` (`900`)
- `email: string`
- `roles: string[]` (preserva valores brutos; helpers verificam `ROLE_ADMIN`, `ROLE_ATENDENTE`, `ROLE_CLIENTE`)
- `clienteCodigo?: number | null` (planejado na Fase 3 para vincular `ROLE_CLIENTE` ao próprio cadastro de cliente)

---

## 3. Entidades e DTOs Tipados do Frontend

### Autenticação
- **`LoginRequest`**: `{ email: string; senha: string }`
- **`TokenResponse`**: `{ tipo: string; accessToken: string; expiresInSeconds: number; email: string; roles: string[]; clienteCodigo?: number | null }`

### Categoria
- **`CategoriaRequest`**: `{ nome: string; valorDiaria: number }` (validações: `nome` obrigatório; `valorDiaria >= 0.01`)
- **`CategoriaResponse`**: `{ codigo: number; nome: string; valorDiaria: number }`

### Veículo
- **`VeiculoRequest`**: `{ placa: string; modelo: string; marca: string; ano: number; status?: StatusVeiculo; categoriaCodigo: number }` (validações: `placa`, `modelo`, `marca`, `categoriaCodigo` obrigatórios; `ano >= 1900`)
- **`VeiculoResponse`**: `{ codigo: number; placa: string; modelo: string; marca: string; ano: number; status: StatusVeiculo; categoria: CategoriaResponse }`
- **`VeiculoResumo`**: `{ codigo: number; placa: string; modelo: string; marca: string }`
- **`VeiculoFiltro`**: `{ categoriaCodigo?: number; status?: StatusVeiculo; modelo?: string; page?: number; size?: number }`

### Cliente e Endereço Embutido
- **`Endereco`**: `{ logradouro: string; numero: string; complemento?: string | null; bairro: string; cep: string; cidade: string; estado: string }` (`complemento` opcional; demais obrigatórios)
- **`ClienteRequest`**: `{ nome: string; cnh: string; telefone: string; ativo?: boolean; endereco: Endereco }`
- **`ClienteAtivoRequest`**: `{ ativo: boolean }`
- **`ClienteResponse`**: `{ codigo: number; nome: string; cnh: string; telefone: string; ativo: boolean; endereco: Endereco }`
- **`ClienteResumo`**: `{ codigo: number; nome: string; cnh: string }`
- **`ClienteFiltro`**: `{ nome?: string; cnh?: string; page?: number; size?: number }`

### Reserva
- **`ReservaRequest`**: `{ clienteCodigo?: number; veiculoCodigo: number; dataRetirada: string; dataDevolucao: string }`
  - Datas civis no formato `YYYY-MM-DD` (nunca convertidas via `toISOString()` com deslocamento UTC).
  - Para `ROLE_CLIENTE`, `clienteCodigo` é resolvido/validado pelo backend conforme ajuste da Fase 3.
- **`ReservaResponse`**: `{ codigo: number; dataReserva: string; dataRetirada: string; dataDevolucao: string; valorTotal: number; motivoCancelamento: string | null; status: StatusReserva; cliente: ClienteResumo; veiculo: VeiculoResumo }`
- **`CancelamentoReservaRequest`**: `{ motivo: string }` (`motivo` obrigatório e não vazio)
- **`ReservaFiltro`**: `{ dataInicio?: string; dataFim?: string; clienteCodigo?: number; veiculoCodigo?: number; status?: StatusReserva; page?: number; size?: number }`

### Pagamento
- **`PagamentoRequest`**: `{ reservaCodigo?: number; valor: number; formaPagamento: FormaPagamento; status?: StatusPagamento; codigoTransacao: string }` (validações: `valor >= 0.01`, `formaPagamento` obrigatório, `codigoTransacao` obrigatório)
- **`PagamentoResponse`**: `{ codigo: number; dataPagamento: string; valor: number; formaPagamento: FormaPagamento; status: StatusPagamento; codigoTransacao: string; reservaCodigo: number }`

### Usuário e Permissões (`ROLE_ADMIN`)
- **`UsuarioRequest` (criação)**: `{ nome: string; email: string; senha: string; permissoes: string[] }` (`nome`/`email` máx. 150, `senha` mín. 6)
- **`UsuarioAtualizacaoRequest` (edição — ajuste Fase 4)**: `{ nome: string; email: string; senha?: string | null; permissoes: string[] }` (senha opcional; se informada, mín. 6)
- **`UsuarioResponse`**: `{ codigo: number; nome: string; email: string; permissoes: string[] }`

---

## 4. Transições de Estado e Regras Visuais Derivadas

| Status Atual da Reserva | Ações Permitidas na UI | Perfis Autorizados | Próximo Status (Reserva / Veículo) |
|---|---|---|---|
| `PENDENTE` | Registrar pagamento (`APROVADO` ou `RECUSADO`) | Admin, Atendente, Cliente (própria) | `APROVADO` → `RESERVADA` / `RESERVADO`; `RECUSADO` → permanece `PENDENTE` |
| `PENDENTE` | Cancelar com justificativa (`motivo`) | Admin, Atendente, Cliente (própria) | `CANCELADA` / `DISPONIVEL` |
| `RESERVADA` | Confirmar retirada | **Apenas Admin e Atendente** | `EM_ANDAMENTO` / `EM_USO` |
| `RESERVADA` | Cancelar com justificativa (`motivo`) | Admin, Atendente, Cliente (própria) | `CANCELADA` / `DISPONIVEL` |
| `EM_ANDAMENTO` | Registrar devolução | **Apenas Admin e Atendente** | `CONCLUIDA` / `DISPONIVEL` |
| `CONCLUIDA` | Somente leitura (linha do tempo e histórico) | Todos autorizados | Estado terminal |
| `CANCELADA` | Somente leitura (exibe `motivoCancelamento`) | Todos autorizados | Estado terminal |
