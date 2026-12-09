# Feature Specification: Vehicle Rental API (API de Locação de Veículos)

**Feature Branch**: `001-vehicle-rental-api`

**Created**: 2026-11-29

**Status**: Draft

**Input**: User description: "Crie uma API de locação de veículos conforme docs/model-diagram.jpg. Implemente CRUD de categorias, veículos, clientes com endereço embutido, reservas e pagamentos. Cliente possui CNH, telefone e status ativo/inativo; cliente inativo não pode realizar novas reservas. Veículo possui placa única, modelo, marca, ano, categoria e status (DISPONIVEL, RESERVADO, EM_USO, INATIVO). Reserva vincula um cliente a um veículo em um período (dataRetirada até dataDevolucao); dataRetirada deve ser igual ou posterior à data atual e anterior à dataDevolucao. Criação da reserva começa com status PENDENTE; ao registrar pagamento APROVADO, muda para RESERVADA. Pagamento possui dataPagamento, valor positivo, forma (PIX, CARTAO_CREDITO, CARTAO_DEBITO) e status. Não permitir sobreposição de reservas confirmadas ou em andamento para o mesmo veículo. Permitir cancelamento apenas de reservas PENDENTES ou RESERVADAS com justificativa. Buscar clientes por parte do nome ou CNH. Filtrar veículos por categoria, status e modelo. Filtrar reservas por período de retirada, cliente, veículo e status com filtros combinados por AND e paginação. Admin possui acesso irrestrito; Atendente gerencia retiradas/devoluções e validações; Cliente consulta e reserva. Incluir autenticação JWT, Swagger e execução com PostgreSQL. Produza até cinco histórias Como/quero/para e critérios de aceitação curtos."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Gestão Cadastral de Frota e Clientes (Priority: P1)

**Como** Atendente ou Administrador,  
**quero** cadastrar e gerenciar categorias de veículos, veículos com placa única e clientes com endereço residencial embutido,  
**para** manter a base de dados organizada e a frota devidamente precificada e pronta para locação.

**Why this priority**: É a fundação do negócio; sem cadastro de categorias, veículos e clientes, nenhuma operação de aluguel ou consulta pode existir.

**Independent Test**: Pode ser testado de forma isolada através do cadastro completo de uma categoria, de um veículo com placa única e de um cliente ativo com endereço, verificando a persistência e validações de unicidade.

**Acceptance Scenarios**:

1. **Given** dados válidos de categoria, veículo e cliente ativo com endereço completo, **When** o cadastro for submetido, **Then** o sistema registra cada entidade com identificador único e status inicial apropriado.
2. **Given** uma tentativa de cadastrar veículo com placa já existente ou cliente com CNH duplicada, **When** a solicitação for processada, **Then** o sistema rejeita a operação com mensagem indicando a duplicidade.
3. **Given** um cliente com dados cadastrais desatualizados ou marcado como inativo, **When** o operador atualizar seus dados ou status, **Then** as alterações são salvas e refletidas nas consultas imediatas.

---

### User Story 2 - Criação e Validação de Reservas de Veículos (Priority: P2)

**Como** Cliente ou Atendente,  
**quero** consultar veículos disponíveis e solicitar uma reserva para um período determinado (data de retirada até devolução),  
**para** assegurar a locação do veículo desejado sem conflito de agenda com outras reservas.

**Why this priority**: É a funcionalidade central de negócio da locadora, garantindo que clientes consigam reservar carros com validação prévia de disponibilidade temporal e integridade de datas.

**Independent Test**: Pode ser testado criando uma reserva para um cliente ativo e veículo disponível em datas futuras válidas, verificando se o status inicial gerado é PENDENTE e se o cálculo do valor total está correto.

**Acceptance Scenarios**:

1. **Given** um cliente ativo e um veículo disponível, **When** a reserva for solicitada com data de retirada igual ou posterior a hoje e anterior à data de devolução, **Then** o sistema gera a reserva com status PENDENTE e calcula o valor total com base na diária da categoria.
2. **Given** um cliente com status inativo, **When** tentar realizar uma nova reserva, **Then** o sistema bloqueia a criação informando que o cliente está inativo.
3. **Given** um veículo já comprometido em reservas confirmadas (RESERVADA) ou em andamento (EM_USO), **When** houver solicitação de reserva para período sobreposto, **Then** o sistema rejeita a solicitação por indisponibilidade de agenda.
4. **Given** uma solicitação com data de retirada retroativa ou data de retirada posterior ou igual à data de devolução, **When** a validação for executada, **Then** o sistema recusa a operação com mensagem de erro cronológico.

---

### User Story 3 - Processamento de Pagamento e Confirmação da Reserva (Priority: P3)

**Como** Cliente ou Atendente,  
**quero** registrar o pagamento de uma reserva pendente via PIX, Cartão de Crédito ou Cartão de Débito,  
**para** efetivar a reserva e garantir o veículo no pátio com status confirmado (RESERVADA).

**Why this priority**: Sem a confirmação financeira, a reserva não avança para o status garantido de locação, sendo etapa fundamental do fluxo comercial.

**Independent Test**: Pode ser testado submetendo um pagamento com valor positivo e forma de pagamento válida para uma reserva PENDENTE, verificando a transição imediata para status RESERVADA quando o pagamento for APROVADO.

**Acceptance Scenarios**:

1. **Given** uma reserva com status PENDENTE, **When** for registrado um pagamento com valor positivo condizente e status APROVADO via PIX, Crédito ou Débito, **Then** o sistema registra o pagamento e atualiza a reserva para RESERVADA e o veículo para RESERVADO.
2. **Given** um registro de pagamento com valor zerado, negativo ou forma de pagamento inválida, **When** o pagamento for submetido, **Then** o sistema recusa o registro e mantém a reserva inalterada.
3. **Given** um pagamento cujo status retornado seja RECUSADO, **When** processado pelo sistema, **Then** o pagamento é registrado com falha e a reserva permanece como PENDENTE.

---

### User Story 4 - Ciclo de Vida da Reserva: Retirada, Devolução e Cancelamento (Priority: P4)

**Como** Atendente ou Administrador,  
**quero** registrar a retirada do veículo, a conclusão da devolução ou o cancelamento justificado da reserva,  
**para** manter o controle operacional do pátio e liberar veículos devolvidos ou desmarcados.

**Why this priority**: Permite a gestão operacional física das locações no balcão e a liberação de frota ociosa ou cancelada.

**Independent Test**: Pode ser testado avançando uma reserva RESERVADA para EM_USO na retirada do carro, concluindo-a para CONCLUIDA na devolução, ou cancelando com motivo textual uma reserva elegível.

**Acceptance Scenarios**:

1. **Given** uma reserva com status RESERVADA, **When** o atendente confirmar a retirada do veículo pelo cliente, **Then** a reserva transiciona para EM_ANDAMENTO e o veículo para EM_USO.
2. **Given** uma reserva com status EM_ANDAMENTO, **When** o atendente registrar a devolução física do carro, **Then** a reserva transiciona para CONCLUIDA e o veículo volta a ficar DISPONIVEL.
3. **Given** uma reserva com status PENDENTE ou RESERVADA, **When** for solicitado o cancelamento acompanhado de justificativa textual, **Then** o status da reserva muda para CANCELADA, o motivo é registrado e o veículo volta ao status DISPONIVEL.
4. **Given** uma reserva que já esteja em EM_ANDAMENTO ou CONCLUIDA, **When** houver tentativa de cancelamento, **Then** o sistema rejeita a operação informando que apenas reservas PENDENTES ou RESERVADAS podem ser canceladas.

---

### User Story 5 - Controle de Acesso e Consultas Avançadas Filtradas (Priority: P5)

**Como** Usuário do Sistema (Admin, Atendente ou Cliente),  
**quero** autenticar-me com credenciais seguras e consultar clientes, veículos e reservas usando filtros combinados e paginação conforme meu perfil de permissão,  
**para** obter visibilidade rápida, segura e organizada das operações sem sobrecarga de dados.

**Why this priority**: Garante que dados sensíveis e operações críticas sejam resguardados de acordo com os perfis de acesso, oferecendo ferramentas de busca eficientes para tomadas de decisão.

**Independent Test**: Pode ser testado gerando tokens de acesso para cada perfil (Admin, Atendente, Cliente) e executando buscas paginadas e filtradas em clientes (por nome/CNH), veículos (categoria/status/modelo) e reservas (período/cliente/veículo/status).

**Acceptance Scenarios**:

1. **Given** credenciais válidas de um usuário, **When** a autenticação for solicitada, **Then** o sistema emite um token de acesso seguro contendo as permissões associadas.
2. **Given** uma busca de clientes por parte do nome ou número da CNH, **When** executada por Atendente ou Admin, **Then** o sistema retorna os registros correspondentes com suporte à paginação.
3. **Given** filtros combinados (AND) por categoria, status e modelo de veículos, **When** a listagem for consultada, **Then** o sistema retorna apenas veículos que atendam simultaneamente a todos os critérios informados.
4. **Given** filtros combinados (AND) por período de retirada, cliente, veículo e status para reservas, **When** a consulta paginada for executada, **Then** os resultados retornados respeitam todos os filtros e os limites de página/tamanho solicitados.
5. **Given** um usuário com perfil Cliente, **When** tentar acessar operações restritas a Atendentes ou Admins (como cadastro de veículos ou alteração de status), **Then** o sistema nega o acesso por autorização insuficiente.

---

### Edge Cases

- **Tentativa de reserva com sobreposição exata de limites**: Tentativa de reserva em que as datas coincidam com intervalos já reservados é bloqueada para evitar duplo agendamento no mesmo dia.
- **Inativação de cliente com reserva ativa**: Se um cliente com reserva confirmada for inativado posteriormente, ele não pode criar novas reservas, mas a reserva existente é preservada para consulta ou cancelamento justificado pelo atendente.
- **Concorrência de reservas no mesmo veículo e período**: Duas solicitações simultâneas para o mesmo veículo em datas conflitantes são tratadas de forma consistente, permitindo apenas a primeira e rejeitando a segunda por indisponibilidade.
- **Cancelamento com justificativa em branco ou nula**: A tentativa de cancelamento de reserva elegível sem texto explicativo de justificativa é rejeitada pelo sistema.
- **Tentativa de pagamento em reserva já cancelada ou concluída**: Submissão de pagamento para reservas que já saíram do status PENDENTE é sumariamente bloqueada.
- **Filtros com paginação fora do intervalo**: Solicitação de página inexistente ou parâmetros inválidos responde com lista vazia estruturada sem falha ou degradação do sistema.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: O sistema DEVE disponibilizar gerenciamento cadastral (CRUD) completo para Categorias de veículos (nome e valor da diária).
- **FR-002**: O sistema DEVE disponibilizar gerenciamento cadastral (CRUD) para Veículos, contendo código, placa única, modelo, marca, ano, categoria vinculada e status operacional (`DISPONIVEL`, `RESERVADO`, `EM_USO`, `INATIVO`).
- **FR-003**: O sistema DEVE disponibilizar gerenciamento cadastral (CRUD) para Clientes, contendo código, nome, CNH única, telefone, status de atividade (`ativo: Boolean`) e endereço residencial embutido (`logradouro`, `numero`, `complemento`, `bairro`, `cep`, `cidade`, `estado`).
- **FR-004**: O sistema DEVE impedir que clientes inativos realizem novas solicitações de reserva.
- **FR-005**: O sistema DEVE validar períodos de reserva garantindo que a data de retirada seja igual ou posterior à data atual e estritamente anterior à data de devolução.
- **FR-006**: O sistema DEVE inicializar novas reservas com status `PENDENTE`.
- **FR-007**: O sistema DEVE calcular o valor total estimado da reserva com base na quantidade de dias do período e no valor da diária da categoria do veículo.
- **FR-008**: O sistema DEVE registrar pagamentos associados a reservas contendo código, data do pagamento, valor positivo, forma de pagamento (`PIX`, `CARTAO_CREDITO`, `CARTAO_DEBITO`), status (`PENDENTE`, `APROVADO`, `RECUSADO`) e código de transação.
- **FR-009**: Ao registrar um pagamento com status `APROVADO` para uma reserva `PENDENTE`, o sistema DEVE atualizar o status da reserva para `RESERVADA` e o status do veículo para `RESERVADO`.
- **FR-010**: O sistema DEVE impedir a criação ou confirmação de reservas que apresentem sobreposição de datas para o mesmo veículo com outras reservas que estejam com status `RESERVADA` ou `EM_ANDAMENTO`.
- **FR-011**: O sistema DEVE permitir a transição de reserva de `RESERVADA` para `EM_ANDAMENTO` (e veículo para `EM_USO`) no momento da retirada pelo cliente.
- **FR-012**: O sistema DEVE permitir a transição de reserva de `EM_ANDAMENTO` para `CONCLUIDA` (e veículo de volta para `DISPONIVEL`) no momento da devolução física do veículo.
- **FR-013**: O sistema DEVE permitir o cancelamento exclusivo de reservas com status `PENDENTE` ou `RESERVADA`, exigindo obrigatoriamente um motivo textual de cancelamento e liberando o veículo associado para `DISPONIVEL`.
- **FR-014**: O sistema DEVE fornecer funcionalidade de busca de clientes por parte do nome (insensível a maiúsculas/minúsculas) ou por número da CNH.
- **FR-015**: O sistema DEVE fornecer funcionalidade de busca e filtragem de veículos por categoria, status e modelo, combinando filtros aplicados via operador lógico AND com suporte a paginação.
- **FR-016**: O sistema DEVE fornecer funcionalidade de busca e filtragem de reservas por período de retirada (data inicial e final), cliente, veículo e status, combinando filtros aplicados via operador lógico AND com suporte a paginação.
- **FR-017**: O sistema DEVE implementar controle de autenticação e perfis de permissão baseado em três níveis:
  - `Admin`: Acesso irrestrito a todas as operações e cadastros.
  - `Atendente`: Gestão de retiradas, devoluções, validações cadastrais e operacionais.
  - `Cliente`: Consulta de veículos disponíveis e criação/gestão de suas próprias reservas.
- **FR-018**: O sistema DEVE expor documentação interativa completa de todos os endpoints e contratos da API.

### Key Entities *(include if feature involves data)*

- **Categoria**: Representa a classe do veículo (ex: Econômico, SUV, Luxo) e define o valor da diária de locação. Possui código, nome e valorDiaria.
- **Veículo**: Representa a unidade automotiva física disponível para locação. Possui código, placa (identificador único), modelo, marca, ano, status (`DISPONIVEL`, `RESERVADO`, `EM_USO`, `INATIVO`) e associação a uma Categoria.
- **Cliente**: Representa o locatário do serviço. Possui código, nome, CNH (única), telefone, status ativo/inativo e um endereço residencial embutido (logradouro, numero, complemento, bairro, cep, cidade, estado).
- **Reserva**: Vincula um Cliente a um Veículo por um período delimitado. Possui código, dataReserva, dataRetirada, dataDevolucao, valorTotal, motivoCancelamento e status (`PENDENTE`, `RESERVADA`, `EM_ANDAMENTO`, `CONCLUIDA`, `CANCELADA`).
- **Pagamento**: Registro financeiro da transação associada à Reserva. Possui código, dataPagamento, valor, formaPagamento (`PIX`, `CARTAO_CREDITO`, `CARTAO_DEBITO`), status (`PENDENTE`, `APROVADO`, `RECUSADO`), codigoTransacao e vínculo à Reserva.
- **Usuario e Permissao**: Entidades de segurança para autenticação e autorização dos operadores e clientes do sistema.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Usuários conseguem consultar veículos disponíveis e concluir uma solicitação de reserva em menos de 60 segundos.
- **SC-002**: O sistema garante 100% de consistência na prevenção de sobreposição de reservas para o mesmo veículo em datas coincidentes.
- **SC-003**: 100% das tentativas de cancelamento de reservas são validadas de acordo com a regra de status permitido (`PENDENTE` ou `RESERVADA`) e obrigatoriedade da justificativa.
- **SC-004**: Consultas e filtragens com paginação (clientes, veículos, reservas) retornam os resultados em menos de 1 segundo sob carga nominal de dados.
- **SC-005**: 100% das operações protegidas exigem autenticação válida e barram requisições não autorizadas com base no perfil do usuário (Admin, Atendente, Cliente).

## Assumptions

- O cálculo das diárias considera o número de dias inteiros entre a data de retirada e a data de devolução (sendo no mínimo 1 diária).
- Em pagamentos com PIX ou cartões, o código de transação pode ser gerado pelo sistema ou fornecido na integração financeira simulada.
- O endereço do cliente é uma estrutura embutida diretamente na entidade/tabela do cliente (conforme modelo conceitual fornecido).
- As contas de usuário e permissões iniciais básicas (Admin, Atendente) podem ser criadas via carga inicial ou endpoint de provisionamento para viabilizar os testes.
