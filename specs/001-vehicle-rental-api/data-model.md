# Data Model: Vehicle Rental API (Locadora API)

**Feature**: `001-vehicle-rental-api`  
**Date**: 2026-11-29  

Este documento descreve as entidades de domínio, objetos de valor embutidos, enumerações, relacionamentos e regras de validação para o banco de dados e camadas de persistência.

---

## 1. Diagrama de Relacionamento de Entidades

```mermaid
erDiagram
    CATEGORIA ||--o{ VEICULO : "possui"
    CLIENTE ||--o{ RESERVA : "realiza"
    VEICULO ||--o{ RESERVA : "alocado_em"
    RESERVA ||--o{ PAGAMENTO : "gera"
    USUARIO }o--o{ PERMISSAO : "possui"

    CATEGORIA {
        bigint codigo PK
        varchar nome
        decimal valorDiaria
    }

    VEICULO {
        bigint codigo PK
        varchar placa UK
        varchar modelo
        varchar marca
        int ano
        varchar status
        bigint categoria_codigo FK
    }

    CLIENTE {
        bigint codigo PK
        varchar nome
        varchar cnh UK
        varchar telefone
        boolean ativo
        varchar logradouro
        varchar numero
        varchar complemento
        varchar bairro
        varchar cep
        varchar cidade
        varchar estado
    }

    RESERVA {
        bigint codigo PK
        date dataReserva
        date dataRetirada
        date dataDevolucao
        decimal valorTotal
        varchar motivoCancelamento
        varchar status
        bigint cliente_codigo FK
        bigint veiculo_codigo FK
    }

    PAGAMENTO {
        bigint codigo PK
        date dataPagamento
        decimal valor
        varchar formaPagamento
        varchar status
        varchar codigoTransacao
        bigint reserva_codigo FK
    }

    USUARIO {
        bigint codigo PK
        varchar nome
        varchar email UK
        varchar senha
    }

    PERMISSAO {
        bigint codigo PK
        varchar descricao UK
    }
```

---

## 2. Entidades de Domínio

### 2.1 Categoria (`categoria`)
Representa a classificação e tarifa básica de um grupo de veículos.

| Campo | Tipo Java | Tipo BD | Restrições / Validações | Descrição |
|---|---|---|---|---|
| `codigo` | `Long` | `BIGINT` | PK, Auto Increment | Identificador único da categoria |
| `nome` | `String` | `VARCHAR(100)` | Not Null, Not Blank | Nome descritivo (ex: Compacto, SUV, Luxo) |
| `valorDiaria` | `BigDecimal` | `NUMERIC(12,2)` | Not Null, DecimalMin("0.01") | Valor unitário cobrado por diária |

### 2.2 Veiculo (`veiculo`)
Representa uma unidade veicular disponível para locação no pátio.

| Campo | Tipo Java | Tipo BD | Restrições / Validações | Descrição |
|---|---|---|---|---|
| `codigo` | `Long` | `BIGINT` | PK, Auto Increment | Identificador único do veículo |
| `placa` | `String` | `VARCHAR(10)` | Not Null, Not Blank, Unique | Placa identificadora do veículo |
| `modelo` | `String` | `VARCHAR(100)` | Not Null, Not Blank | Modelo (ex: Onix, Corolla, Renegade) |
| `marca` | `String` | `VARCHAR(100)` | Not Null, Not Blank | Fabricante/Marca (ex: Chevrolet, Toyota, Jeep) |
| `ano` | `Integer` | `INTEGER` | Not Null, Min(1900) | Ano de fabricação/modelo |
| `status` | `StatusVeiculo` | `VARCHAR(30)` | Not Null, Enum STRING | Status atual (`DISPONIVEL`, `RESERVADO`, `EM_USO`, `INATIVO`) |
| `categoria` | `Categoria` | `BIGINT` | FK, Not Null, ManyToOne LAZY | Categoria vinculada ao veículo |

### 2.3 Cliente (`cliente`)
Pessoa física cadastrada para locação de veículos.

| Campo | Tipo Java | Tipo BD | Restrições / Validações | Descrição |
|---|---|---|---|---|
| `codigo` | `Long` | `BIGINT` | PK, Auto Increment | Identificador único do cliente |
| `nome` | `String` | `VARCHAR(150)` | Not Null, Not Blank | Nome completo do cliente |
| `cnh` | `String` | `VARCHAR(20)` | Not Null, Not Blank, Unique | Número de CNH único |
| `telefone` | `String` | `VARCHAR(20)` | Not Null, Not Blank | Telefone de contato |
| `ativo` | `Boolean` | `BOOLEAN` | Not Null, Default true | Indica se o cliente está ativo para novas reservas |
| `endereco` | `Endereco` | Embutido | `@Embedded`, Not Null | Objeto de valor contendo os campos de endereço |

#### Objeto Embutido: Endereco (`@Embeddable`)
- `logradouro`: `String`, `VARCHAR(150)`, Not Null
- `numero`: `String`, `VARCHAR(20)`, Not Null
- `complemento`: `String`, `VARCHAR(100)`, Opcional (Nullable)
- `bairro`: `String`, `VARCHAR(100)`, Not Null
- `cep`: `String`, `VARCHAR(10)`, Not Null (Formato CEP)
- `cidade`: `String`, `VARCHAR(100)`, Not Null
- `estado`: `String`, `VARCHAR(50)`, Not Null (UF)

### 2.4 Reserva (`reserva`)
Contrato temporário de locação vinculando um cliente a um veículo.

| Campo | Tipo Java | Tipo BD | Restrições / Validações | Descrição |
|---|---|---|---|---|
| `codigo` | `Long` | `BIGINT` | PK, Auto Increment | Identificador único da reserva |
| `dataReserva` | `LocalDate` | `DATE` | Not Null | Data em que a reserva foi solicitada |
| `dataRetirada` | `LocalDate` | `DATE` | Not Null, $\ge$ data atual | Data agendada para retirada do veículo |
| `dataDevolucao` | `LocalDate` | `DATE` | Not Null, $>$ `dataRetirada` | Data agendada para devolução do veículo |
| `valorTotal` | `BigDecimal` | `NUMERIC(12,2)` | Not Null, DecimalMin("0.01") | Valor calculado da locação |
| `motivoCancelamento` | `String` | `VARCHAR(500)` | Nullable, Obrigatório se CANCELADA | Justificativa fornecida no cancelamento |
| `status` | `StatusReserva` | `VARCHAR(30)` | Not Null, Enum STRING | Status atual da reserva |
| `cliente` | `Cliente` | `BIGINT` | FK, Not Null, ManyToOne LAZY | Cliente titular da reserva |
| `veiculo` | `Veiculo` | `BIGINT` | FK, Not Null, ManyToOne LAZY | Veículo reservado |

### 2.5 Pagamento (`pagamento`)
Registro de cobrança associado a uma reserva.

| Campo | Tipo Java | Tipo BD | Restrições / Validações | Descrição |
|---|---|---|---|---|
| `codigo` | `Long` | `BIGINT` | PK, Auto Increment | Identificador único do pagamento |
| `dataPagamento` | `LocalDate` | `DATE` | Not Null | Data da efetivação do pagamento |
| `valor` | `BigDecimal` | `NUMERIC(12,2)` | Not Null, Positive | Valor transacionado |
| `formaPagamento` | `FormaPagamento` | `VARCHAR(30)` | Not Null, Enum STRING | `PIX`, `CARTAO_CREDITO`, `CARTAO_DEBITO` |
| `status` | `StatusPagamento` | `VARCHAR(30)` | Not Null, Enum STRING | `PENDENTE`, `APROVADO`, `RECUSADO` |
| `codigoTransacao` | `String` | `VARCHAR(100)` | Not Null | Código identificador gerado ou retornado |
| `reserva` | `Reserva` | `BIGINT` | FK, Not Null, ManyToOne LAZY | Reserva referente ao pagamento |

### 2.6 Usuario (`usuario`) e Permissao (`permissao`)
Controle de acesso e autorização no sistema.

| Entidade | Campos | Descrição |
|---|---|---|
| `Usuario` | `codigo` (PK), `nome` (VARCHAR), `email` (VARCHAR UK), `senha` (VARCHAR BCrypt), `permissoes` (ManyToMany) | Operador ou cliente autenticável |
| `Permissao` | `codigo` (PK), `descricao` (VARCHAR UK) | Permissões (ex: `ROLE_ADMIN`, `ROLE_ATENDENTE`, `ROLE_CLIENTE`) |

---

## 3. Máquinas de Estados e Transições

### 3.1 Ciclo de Vida da Reserva (`StatusReserva`)

```mermaid
stateDiagram-v2
    [*] --> PENDENTE : Criação da Reserva
    PENDENTE --> RESERVADA : Pagamento APROVADO
    PENDENTE --> CANCELADA : Cancelamento com Justificativa
    RESERVADA --> EM_ANDAMENTO : Retirada do Veículo
    RESERVADA --> CANCELADA : Cancelamento com Justificativa
    EM_ANDAMENTO --> CONCLUIDA : Devolução Física do Veículo
    CONCLUIDA --> [*]
    CANCELADA --> [*]
```

### 3.2 Ciclo de Vida do Veículo (`StatusVeiculo`)

```mermaid
stateDiagram-v2
    [*] --> DISPONIVEL : Cadastro inicial
    DISPONIVEL --> RESERVADO : Reserva vinculada APROVADA
    DISPONIVEL --> INATIVO : Manutenção ou Baixa
    INATIVO --> DISPONIVEL : Reativação
    RESERVADO --> EM_USO : Cliente retira veículo
    RESERVADO --> DISPONIVEL : Reserva cancelada
    EM_USO --> DISPONIVEL : Cliente devolve veículo
```

---

## 4. Regras de Integridade e Invariantes do Domínio

1. **Unicidade**:
   - `Veiculo.placa` é estritamente única no sistema.
   - `Cliente.cnh` é estritamente única no sistema.
   - `Usuario.email` é estritamente único.
2. **Cronologia de Reserva**:
   - $\text{dataRetirada} \ge \text{dataAtual}$
   - $\text{dataRetirada} < \text{dataDevolucao}$
3. **Elegibilidade do Cliente**:
   - Somente clientes com `ativo == true` podem abrir novas reservas.
4. **Sem Cascade Remove**:
   - Nenhuma exclusão em cascata é aplicada de Reserva para Cliente/Veículo ou de Pagamento para Reserva. Entidades financeiras e cadastrais mantêm integridade referencial estrita.
5. **Conflito de Agendamento (Sobreposição)**:
   - Para um veículo $V$, não pode existir outra reserva $R'$ com status $\in \{\text{RESERVADA}, \text{EM\_ANDAMENTO}\}$ cujo intervalo $[\text{dataRetirada}', \text{dataDevolucao}']$ coincida com o intervalo $[\text{dataRetirada}, \text{dataDevolucao}]$.
