# Feature Specification: Interface Web da Locadora de Veículos

**Feature Branch**: `002-vehicle-rental-frontend`

**Created**: 2026-12-02

**Status**: Draft

**Input**: User description: "Especifique o frontend Angular da aplicação de locadora de veículos, usando specs/001-vehicle-rental-api/spec.md, docs/model-diagram.jpg e as referências Figma de docs/tutorial-frontend.md. A inspeção técnica da API e o mapa de telas ocorrerão no planejamento. Perfis: Admin (acesso irrestrito), Atendente (retiradas, devoluções, validações e cadastros operacionais) e Cliente (consulta veículos disponíveis e cria/acompanha as próprias reservas). Funcionalidades: Login e logout com JWT; CRUD de categorias, veículos e clientes com endereço embutido; busca de clientes por nome ou CNH; filtro de veículos por categoria, status e modelo; filtro de reservas por período de retirada, cliente, veículo e status combinados por AND e paginação no servidor; ciclo completo de reservas (PENDENTE, pagamento APROVADO/RECUSADO, RESERVADA, retirada EM_ANDAMENTO, devolução CONCLUIDA, cancelamento com justificativa); bloqueios de cliente inativo, datas inválidas e sobreposição; estados de carregamento, lista vazia e erros 400/401/403/404/409; restrições de perfil; divergências com o protótipo; referências Figma agrupadas em componentes e variações; até cinco histórias Como/quero/para com critérios de aceitação curtos."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Autenticação, Sessão e Navegação por Perfil (Priority: P1)

**Como** Usuário do sistema (Admin, Atendente ou Cliente),  
**quero** autenticar-me com minhas credenciais, visualizar a área inicial e o menu compatíveis com o meu perfil e encerrar minha sessão quando desejar,  
**para** acessar com segurança apenas as operações permitidas à minha função.

**Why this priority**: É a porta de entrada obrigatória da aplicação; define a identidade do usuário, protege o acesso a dados operacionais e direciona cada perfil ao seu fluxo principal.

**Independent Test**: Pode ser testado de forma isolada realizando login inválido, login válido com cada um dos três perfis, tentativa de navegação direta para uma rota restrita e logout.

**Acceptance Scenarios**:

1. **Given** um usuário não autenticado na tela de login, **When** informar credenciais válidas de Admin ou Atendente, **Then** o sistema inicia a sessão e exibe a visão geral administrativa com o menu correspondente às permissões do perfil.
2. **Given** um usuário não autenticado na tela de login, **When** informar credenciais válidas de Cliente, **Then** o sistema inicia a sessão e exibe a área inicial do cliente (consulta de veículos disponíveis e minhas reservas), sem opções administrativas ou operacionais.
3. **Given** credenciais incorretas no login, **When** o usuário tentar entrar, **Then** o sistema permanece na tela de login e exibe uma mensagem clara de falha de autenticação.
4. **Given** um usuário autenticado, **When** acionar sair ou quando a sessão expirar (401), **Then** a sessão é encerrada e o usuário retorna à tela de login; se tentar acessar rota sem permissão (403), o sistema exibe a tela de acesso negado.

---

### User Story 2 - Gestão de Categorias, Veículos e Clientes (Priority: P2)

**Como** Admin ou Atendente,  
**quero** listar, filtrar, cadastrar, editar, ativar/inativar e excluir categorias (conforme minha permissão), veículos e clientes com endereço embutido,  
**para** manter a frota precificada e a base de clientes atualizada, consistente e pronta para locação.

**Why this priority**: Viabiliza os cadastros mestres necessários para que veículos sejam ofertados e clientes possam realizar locações com integridade cadastral.

**Independent Test**: Pode ser testado criando, editando, filtrando e tentando excluir registros de categoria, veículo e cliente (incluindo tentativas de placa/CNH duplicadas e exclusão com vínculo).

**Acceptance Scenarios**:

1. **Given** um Admin na tela de categorias, **When** criar, editar ou excluir uma categoria, **Then** a lista reflete a alteração após confirmação; para um Atendente, a listagem é exibida apenas em modo de consulta sem ações de escrita.
2. **Given** um Admin ou Atendente na tela de veículos, **When** combinar filtros de categoria, status e modelo com paginação, **Then** apenas veículos que atendam a todos os critérios (AND) são exibidos com seus indicadores de status (`DISPONIVEL`, `RESERVADO`, `EM_USO`, `INATIVO`).
3. **Given** um Admin ou Atendente na tela de clientes, **When** buscar por parte do nome ou CNH, cadastrar/editar dados com endereço completo embutido ou alterar o status ativo/inativo, **Then** os resultados e alterações são refletidos imediatamente conforme persistidos pelo servidor.
4. **Given** um cadastro com placa ou CNH já existente, ou uma tentativa de exclusão bloqueada por vínculo (409), **When** o usuário confirmar a ação, **Then** o sistema exibe o motivo do bloqueio e preserva os dados e a lista sem remoção indevida.

---

### User Story 3 - Consulta de Veículos Disponíveis e Nova Reserva (Priority: P3)

**Como** Cliente, Atendente ou Admin,  
**quero** consultar veículos disponíveis e solicitar uma nova reserva informando cliente, veículo e período de locação com visualização do valor estimado,  
**para** agendar a locação com transparência de preço e validação imediata de disponibilidade e elegibilidade.

**Why this priority**: Entrega o fluxo central de geração de valor do negócio, conectando a consulta de frota disponível à criação validada de reservas.

**Independent Test**: Pode ser testado consultando veículos disponíveis como Cliente e criando reservas válidas e inválidas (cliente inativo, datas inválidas e período sobreposto).

**Acceptance Scenarios**:

1. **Given** um usuário com perfil Cliente, **When** acessar a consulta de veículos, **Then** vê apenas veículos disponíveis com suas categorias e diárias, sem acesso a ações de criação, edição ou exclusão de frota.
2. **Given** um cliente ativo, um veículo disponível e um período válido (retirada igual ou posterior a hoje e anterior à devolução), **When** o usuário preencher e confirmar a nova reserva, **Then** o sistema mostra o valor estimado (`dias × diária`), registra a reserva com status `PENDENTE` e exibe o valor total confirmado pelo servidor.
3. **Given** uma tentativa de reserva para cliente inativo, com datas inválidas ou em período sobreposto a reserva confirmada/em andamento, **When** a solicitação for enviada, **Then** o sistema exibe claramente a mensagem de erro retornada pelo servidor sem concluir a criação.

---

### User Story 4 - Pagamento, Ciclo de Vida e Consulta Filtrada de Reservas (Priority: P4)

**Como** Usuário autenticado (Admin, Atendente ou Cliente),  
**quero** pesquisar reservas com filtros combinados e paginação, consultar a linha do tempo de uma reserva, registrar pagamento, cancelar com justificativa e (como Admin ou Atendente) registrar retirada e devolução,  
**para** acompanhar e executar todo o ciclo operacional e financeiro da locação até a conclusão ou cancelamento.

**Why this priority**: Completa o ciclo de vida operacional da reserva (confirmação financeira, retirada no balcão, devolução e cancelamento) com visibilidade filtrada para gestão e acompanhamento do cliente.

**Independent Test**: Pode ser testado percorrendo uma reserva desde `PENDENTE` → pagamento `APROVADO` (`RESERVADA`) → retirada (`EM_ANDAMENTO`) → devolução (`CONCLUIDA`), além de testar pagamento `RECUSADO`, cancelamento com/sem justificativa e combinação de filtros com troca de página.

**Acceptance Scenarios**:

1. **Given** um Admin ou Atendente na lista de reservas, **When** combinar filtros de período de retirada, cliente, veículo e status (AND) e navegar entre páginas, **Then** os filtros são mantidos na paginação, retornam à primeira página ao mudar critérios e são restaurados ao limpar; para o Cliente, são exibidas apenas suas próprias reservas.
2. **Given** uma reserva `PENDENTE` no detalhe da reserva, **When** registrar pagamento com valor positivo (`PIX`, `CARTAO_CREDITO` ou `CARTAO_DEBITO`), **Then** o status `APROVADO` atualiza a reserva para `RESERVADA` após recarga dos dados, enquanto `RECUSADO` mantém a reserva como `PENDENTE`.
3. **Given** um Admin ou Atendente visualizando uma reserva `RESERVADA` ou `EM_ANDAMENTO`, **When** confirmar a retirada ou registrar a devolução, **Then** a reserva evolui respectivamente para `EM_ANDAMENTO` ou `CONCLUIDA` na linha do tempo; essas ações não ficam disponíveis ao perfil Cliente.
4. **Given** uma reserva `PENDENTE` ou `RESERVADA`, **When** solicitar cancelamento sem justificativa, **Then** a ação é bloqueada; ao informar justificativa obrigatória, a reserva muda para `CANCELADA` exibindo o motivo registrado (reservas `EM_ANDAMENTO` ou `CONCLUIDA` não podem ser canceladas).

---

### User Story 5 - Gestão de Usuários, Permissões e Estados da Interface (Priority: P5)

**Como** Administrador e demais usuários do sistema,  
**quero** gerenciar usuários e suas permissões de acesso (exclusivo Admin) e receber retorno visual consistente para carregamento, listas vazias e erros de operação,  
**para** manter a governança de acessos sob controle e garantir previsibilidade em qualquer situação de uso ou falha.

**Why this priority**: Consolida a administração de contas e a confiabilidade da experiência do usuário em cenários de latência, ausência de dados e falhas de comunicação ou validação.

**Independent Test**: Pode ser testado acessando a gestão de usuários como Admin (criação/edição) e como Atendente/Cliente (bloqueio 403), bem como simulando carregamento, buscas sem resultado e erros 400, 404, 409 e falha de conexão.

**Acceptance Scenarios**:

1. **Given** um Admin na tela de usuários e permissões, **When** consultar, cadastrar ou editar um usuário e seus perfis (`Admin`, `Atendente`, `Cliente`), **Then** as alterações são persistidas e refletidas na listagem.
2. **Given** um Atendente ou Cliente tentando acessar a área de usuários, **When** navegar pela interface ou diretamente pelo endereço, **Then** a opção não aparece no menu e o acesso direto resulta em bloqueio de permissão (403).
3. **Given** qualquer consulta ou ação na aplicação, **When** os dados estiverem carregando, não houver resultados ou ocorrer erro 400/404/409 ou falha de conexão, **Then** a interface exibe estado visual adequado (carregamento, lista vazia ou mensagem clara de erro) sem quebrar o fluxo do usuário.

---

### Edge Cases

- **Recarregamento da página com sessão em memória**: Ao recarregar o navegador, a sessão autenticada não é restaurada artificialmente e o usuário é direcionado a realizar novo login com segurança.
- **Página inexistente ou fora do intervalo na paginação**: Ao consultar uma página sem resultados ou após alterar filtros que reduzam o total de registros, a paginação reinicia ou exibe o estado de lista vazia estruturada sem erro inesperado.
- **Divergência entre estimativa local e valor total oficial**: Ao criar uma reserva, a interface exibe a estimativa (`dias × valorDiaria`), mas sempre prevalece e é exibido o `valorTotal` calculado e confirmado pelo servidor.
- **Datas sem distorção de fuso horário**: Datas de retirada e devolução (`AAAA-MM-DD`) devem preservar o dia civil selecionado pelo usuário, sem deslocamento de data causado por conversão de fuso horário.
- **Ação restrita acionada por rota direta ou manipulação na interface**: Mesmo que o usuário acesse uma URL direta ou tente acionar operação não autorizada, o bloqueio do servidor (401/403) prevalece e é refletido pela interface.
- **Exclusão rejeitada por vínculo (409)**: Ao confirmar a exclusão de uma categoria com veículos vinculados ou de um veículo/cliente com vínculos impeditivos, o item permanece visível na listagem e a mensagem de conflito é exibida ao usuário.
- **Cancelamento ou pagamento em status inelegível**: Tentativas de pagar reservas que não estejam `PENDENTE` ou de cancelar reservas `EM_ANDAMENTO`/`CONCLUIDA` devem ser impedidas na interface e, caso submetidas, exibir o erro retornado pelo servidor.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001 (Autenticação e Sessão)**: O sistema DEVE disponibilizar autenticação por e-mail e senha integrada ao serviço de autenticação real, manter o token de sessão apenas em memória, encerrar a sessão no logout ou em respostas `401` e solicitar novo login ao recarregar a aplicação.
- **FR-002 (Autorização e Navegação por Perfil)**: O sistema DEVE adaptar menus, rotas e ações visíveis aos perfis `Admin`, `Atendente` e `Cliente` de acordo com as permissões reais do backend, exibindo estado de acesso negado em respostas `403` e nunca tratando ocultação visual como substituta da segurança do servidor.
- **FR-003 (Gestão de Categorias)**: O sistema DEVE permitir que `Admin` liste, crie, edite e exclua categorias (`nome`, `valorDiaria`), enquanto `Atendente` e `Cliente` têm acesso exclusivamente de consulta conforme o contrato real.
- **FR-004 (Gestão e Filtro de Veículos)**: O sistema DEVE permitir que `Admin` e `Atendente` listem, criem, editem e excluam veículos (`placa` única, `modelo`, `marca`, `ano`, `categoria`, `status` em `DISPONIVEL`, `RESERVADO`, `EM_USO`, `INATIVO`), com filtros combinados por categoria, status e modelo (operador AND), paginação no servidor e tratamento explícito de duplicidade de placa (`409`).
- **FR-005 (Consulta de Veículos pelo Cliente)**: O sistema DEVE exibir ao perfil `Cliente` uma visão dedicada de veículos disponíveis com informações da categoria e valor da diária, sem ações administrativas ou operacionais de cadastro.
- **FR-006 (Gestão e Busca de Clientes)**: O sistema DEVE permitir que `Admin` e `Atendente` listem, busquem por parte do nome ou número da CNH, cadastrem, editem, ativem/inativem e excluam clientes (`nome`, `cnh` única, `telefone`, `ativo` e endereço embutido com `logradouro`, `numero`, `complemento`, `bairro`, `cep`, `cidade`, `estado`), com paginação no servidor e exibição de erro de CNH duplicada (`409`).
- **FR-007 (Confirmação de Exclusão e Bloqueio 409)**: O sistema DEVE exigir confirmação explícita antes de qualquer exclusão e, diante de erro `409` por vínculo de integridade, exibir a justificativa do bloqueio mantendo o item intacto na listagem.
- **FR-008 (Listagem e Filtragem de Reservas)**: O sistema DEVE permitir filtrar reservas por período de retirada (data inicial e final), cliente, veículo e status combinados por operador AND com paginação no servidor, retornando à primeira página quando filtros mudarem, preservando filtros ao trocar de página e restaurando a consulta completa ao limpar filtros; para o perfil `Cliente`, deve restringir a visualização às próprias reservas conforme suportado pelo backend.
- **FR-009 (Criação de Reservas e Validações)**: O sistema DEVE permitir criar reservas selecionando cliente ativo, veículo e datas civis (`dataRetirada` e `dataDevolucao`), exibindo estimativa (`dias × valorDiaria`) antes do envio, apresentando status inicial `PENDENTE` e o `valorTotal` oficial retornado pelo servidor, e exibindo claramente erros retornados para cliente inativo, retirada anterior à data atual, retirada maior ou igual à devolução e sobreposição com reservas `RESERVADA` ou `EM_ANDAMENTO`.
- **FR-010 (Detalhe e Linha do Tempo da Reserva)**: O sistema DEVE apresentar uma visão detalhada da reserva exibindo cliente, veículo, período, valor total, pagamentos vinculados, justificativa de cancelamento (quando aplicável) e a linha do tempo de evolução de status (`PENDENTE`, `RESERVADA`, `EM_ANDAMENTO`, `CONCLUIDA`, `CANCELADA`).
- **FR-011 (Registro de Pagamentos)**: O sistema DEVE permitir registrar pagamentos para reservas `PENDENTE` informando valor numérico positivo, forma (`PIX`, `CARTAO_CREDITO`, `CARTAO_DEBITO`) e status conforme regra do backend, recarregando a reserva após pagamento `APROVADO` para refletir status `RESERVADA` e mantendo `PENDENTE` quando `RECUSADO`.
- **FR-012 (Retirada, Devolução e Cancelamento)**: O sistema DEVE disponibilizar confirmação de retirada (`RESERVADA` → `EM_ANDAMENTO`) e registro de devolução (`EM_ANDAMENTO` → `CONCLUIDA`) exclusivamente para `Admin` e `Atendente`, e permitir cancelamento apenas para reservas `PENDENTE` ou `RESERVADA` com preenchimento obrigatório do motivo (`motivoCancelamento`), atualizando o status para `CANCELADA` e exibindo a justificativa.
- **FR-013 (Gestão de Usuários e Permissões)**: O sistema DEVE permitir exclusivamente ao perfil `Admin` listar, cadastrar e editar usuários e suas permissões (`Admin`, `Atendente`, `Cliente`), bloqueando o acesso aos demais perfis.
- **FR-014 (Estados de Carregamento, Vazio e Erros)**: O sistema DEVE exibir estados claros e consistentes de carregamento, lista vazia e tratamento de erros (`400` validação de campos, `401` não autenticado, `403` acesso negado, `404` recurso não encontrado, `409` conflito/duplicidade/vínculo e falha de conexão/indisponibilidade).
- **FR-015 (Reuso de Componentes e Fidelidade ao Protótipo)**: A interface DEVE consolidar telas e variações de perfil em componentes reutilizáveis (shell, navegação, listagens com filtro/paginação, formulários, chips de status, linha do tempo e diálogos), sem duplicar aplicações ou componentes por perfil ou por modo criar/editar.

### Referências Figma Agrupadas em Componentes e Variações

Mapeamento consolidado de todas as referências de `docs/tutorial-frontend.md` e seus respectivos frames reais catalogados em `docs/mapa-frames-figma.md` (arquivo Figma `zlpZnNYesqQtGFaMGyLP6t`), agrupados por componente reutilizável e suas variações:

| Componente Reutilizável | Variações / Estados Cobertos | Perfis | Frames Figma (`nodeId`) |
|---|---|---|---|
| **Tela de Autenticação** | Login padrão, erro de credenciais inválidas e adaptação responsiva mobile | Todos | `2:3584` (`login`), `2:3632` (`loginerror`), `2:3682` (`mobilelogin`) |
| **Shell e Navegação por Perfil** | Dashboard/menu operacional, estado de carregamento inicial e início/menu do cliente (desktop e mobile) | Admin, Atendente e Cliente | `2:32` (`dashboard`), `2:1070` (`loading`), `2:1127` (`clientcatalog`), `2:3704` (`mobilecatalog`) |
| **Listagem com Filtros, Busca e Paginação** | Categorias (manutenção Admin / leitura Atendente / consulta no catálogo Cliente); Veículos (lista, filtros aplicados, página 2, lista vazia e catálogo disponível Cliente); Clientes (lista, busca nome/CNH, cliente inativo); Reservas (lista, filtros aplicados, página 2, página vazia e minhas reservas Cliente); Usuários e permissões | Conforme perfil | `2:89` (`categories`), `2:146` (`vehicles`), `2:203` (`vehiclesfiltered`), `2:260` (`vehiclespage2`), `2:317` (`vehiclesempty`), `2:1127` (`clientcatalog`), `2:374` (`clients`), `2:416` (`clientssearch`), `2:458` (`clientsinactive`), `2:614` (`reserves`), `2:671` (`reservesfiltered`), `2:3886` (`reservespage2`), `2:728` (`reservesempty`), `2:1169` (`clientreserves`), `2:3780` (`mobilereserves`), `2:842` (`users`) |
| **Formulários Reutilizáveis (Criar / Editar)** | Categoria (novo/editar); Veículo (novo/editar e erro 409 placa duplicada); Cliente com endereço embutido (novo/editar e erro 409 CNH duplicada); Nova reserva (Admin/Atendente, Cliente, mobile, estado de erros de validação e seletores auxiliares de cliente, veículo e período); Usuário e permissões (criar/editar) | Conforme perfil | `2:3025` (`categorycreate`), `2:3042` (`categoryedit`), `2:3071` (`vehiclecreate`), `2:3104` (`vehicleedit`), `2:3135` (`vehicleduplicate`), `2:3181` (`clientcreate`), `2:3232` (`clientedit`), `2:3281` (`clientduplicate`), `2:500` (`newreserve`), `2:1211` (`clientnew`), `2:3744` (`mobilenew`), `2:557` (`reserveerror`), `2:3500` (`chooseclient`), `2:3510` (`choosevehicle`), `2:3524` (`chooseperiod`), `2:3878` (`mobileperiod`), `2:842` (`users`) |
| **Detalhe da Reserva e Linha do Tempo** | Visão detalhada operacional, visão do cliente, versão mobile e cartões resumidos de registros/histórico | Todos | `2:785` (`detail`), `2:1253` (`clientdetail`), `2:3808` (`mobiledetail`), `2:4072`–`2:4102` (`registro2`–`registro5`), `2:4112`–`2:4132` (`historico1`–`historico3`) |
| **Diálogos de Operação Financeira e Ciclo de Vida** | Registrar pagamento (padrão, validação inválida e mobile); Confirmar retirada; Registrar devolução; Cancelar reserva (padrão, justificativa vazia, preenchida e mobile) | Conforme perfil | `2:3345` (`payment`), `2:3385` (`paymentinvalid`), `2:3850` (`mobilepayment`), `2:3475` (`pickup`), `2:3488` (`return`), `2:3427` (`cancel`), `2:3443` (`cancelempty`), `2:3461` (`cancelfilled`), `2:3868` (`mobilecancel`) |
| **Diálogos de Exclusão e Bloqueio por Vínculo (409)** | Confirmação de exclusão de categoria (com alerta de veículos vinculados), veículo e cliente | Admin e Atendente (conforme recurso) | `2:3059` (`categorydelete`), `2:3170` (`vehicledelete`), `2:3334` (`clientdelete`) |
| **Telas de Bloqueio e Erro Global** | Acesso negado (403) e falha de conexão/indisponibilidade de serviço | Todos | `2:899` (`denied`), `2:1013` (`serviceerror`) |

### Permissões Reais da API e Divergências Sinalizadas com o Protótipo

As permissões reais do backend prevalecem sobre qualquer simplificação visual do protótipo. As divergências iniciais identificadas abaixo deverão ser confirmadas e detalhadas durante a inspeção técnica do planejamento:

1. **Autenticação real versus controles de demonstração no protótipo**: O protótipo de login (`2:3584`) inclui atalhos de seleção de perfil de demonstração e botão "Simular credenciais inválidas" (`2:3632`). Na aplicação real, o login deve autenticar estritamente com credenciais reais e não incluir simulação fictícia de sessão ou de erro.
2. **Escopo "Minhas reservas" e vínculo Usuário ↔ Cliente**: O protótipo pressupõe que o perfil `Cliente` visualize e crie automaticamente apenas suas próprias reservas (`2:1169`, `2:1211`, `2:1253`) sem acessar a lista de clientes (`Clientes` é restrito a `Admin` e `Atendente` na API real). O planejamento deverá verificar como o backend vincula o usuário autenticado ao registro de cliente e, se houver lacuna no contrato atual, planejar o ajuste mínimo necessário no backend.
3. **Permissões de Categorias para Atendente**: Na API real, apenas `Admin` pode criar, editar ou excluir categorias; `Atendente` e `Cliente` possuem somente leitura. No shell compartilhado, o `Atendente` deve ver a lista de categorias sem botões de criação, edição ou exclusão.
4. **Exclusão bloqueada por vínculo (409) em todos os cadastros**: O protótipo ilustra explicitamente o aviso de vínculo apenas em `categorydelete` (`2:3059`). Na aplicação real, o tratamento de erro `409` (mantendo o registro na lista e exibindo o motivo) deve ser aplicado de forma consistente também na exclusão de veículos (`2:3170`) e clientes (`2:3334`).
5. **Formulários de Usuários e Permissões**: O protótipo apresenta a tela consolidada `users` (`2:842`) sem frames dedicados de criação e edição de usuário. A interface deverá oferecer o fluxo completo (lista, criação e edição) exclusivo para `Admin`, reutilizando o padrão visual de formulário/diálogo do sistema e respeitando o contrato real de usuários a ser inspecionado no planejamento.
6. **Telas auxiliares de documentação e versões mobile no protótipo**: Os frames `api` (`2:956`), `apiauth` (`2:3536`) e `apicontract` (`2:3550`) são ilustrativos do protótipo navegável e não substituem a documentação interativa nativa da API. Os frames mobile (`2:3682`–`2:3878`) representam a adaptação responsiva dos mesmos fluxos e não devem originar telas ou componentes duplicados.

### Key Entities *(include if feature involves data)*

- **Sessão de Usuário**: Representa o usuário autenticado na interface, incluindo identificação (nome/e-mail), credencial de acesso em memória e conjunto de perfis de permissão (`Admin`, `Atendente`, `Cliente`).
- **Categoria**: Classe tarifária de veículos composta por código, nome e valor da diária.
- **Veículo**: Unidade da frota composta por código, placa única, modelo, marca, ano, categoria vinculada e status (`DISPONIVEL`, `RESERVADO`, `EM_USO`, `INATIVO`).
- **Cliente e Endereço**: Locatário composto por código, nome, CNH única, telefone, status ativo/inativo e endereço residencial embutido (`logradouro`, `numero`, `complemento`, `bairro`, `cep`, `cidade`, `estado`).
- **Reserva**: Solicitação/contrato de locação vinculando um Cliente a um Veículo em um período (`dataRetirada` a `dataDevolucao`), com código, data de reserva, valor total, status (`PENDENTE`, `RESERVADA`, `EM_ANDAMENTO`, `CONCLUIDA`, `CANCELADA`) e motivo de cancelamento quando aplicável.
- **Pagamento**: Transação vinculada a uma Reserva composta por código, data do pagamento, valor positivo, forma (`PIX`, `CARTAO_CREDITO`, `CARTAO_DEBITO`), status (`PENDENTE`, `APROVADO`, `RECUSADO`) e código de transação.
- **Usuário e Permissão**: Cadastro administrativo de contas de acesso e seus respectivos perfis de permissão no sistema.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% dos usuários conseguem realizar login válido, visualizar o menu correspondente ao seu perfil e concluir logout em menos de 30 segundos, sem exposição de opções restritas a perfis não autorizados.
- **SC-002**: Operadores (`Admin` e `Atendente`) conseguem cadastrar e localizar clientes (por nome ou CNH) e veículos (por categoria, status e modelo combinados) em menos de 1 minuto por operação, com 100% dos bloqueios de duplicidade ou vínculo (`409`) exibidos de forma compreensível sem perda de dados na tela.
- **SC-003**: Usuários elegíveis conseguem consultar veículos disponíveis e concluir uma nova reserva em menos de 60 segundos, com 100% das tentativas inválidas (cliente inativo, datas inválidas ou sobreposição) bloqueadas com feedback claro.
- **SC-004**: 100% do ciclo de vida da reserva (`PENDENTE` → pagamento `APROVADO`/`RESERVADA` → retirada/`EM_ANDAMENTO` → devolução/`CONCLUIDA`, ou cancelamento com justificativa/`CANCELADA`) reflete consistentemente o estado persistido no servidor após nova consulta.
- **SC-005**: 100% das tentativas de acesso a rotas ou ações fora das permissões do perfil resultam em bloqueio efetivo (`401`/`403`) com retorno visual apropriado, e 100% das telas contemplam estados de carregamento, lista vazia e erro sem quebra de navegação.

## Assumptions

- A inspeção técnica detalhada de rotas, formatos de payloads, paginação, roles exatas e eventuais lacunas de contrato do backend será conduzida na etapa de planejamento (`/speckit-plan`), antes de qualquer implementação.
- Os frames listados em `docs/tutorial-frontend.md` (seção 9) correspondem aos IDs já mapeados em `docs/mapa-frames-figma.md` para o arquivo Figma conectado (`zlpZnNYesqQtGFaMGyLP6t`), e a leitura visual detalhada dos frames ocorrerá gradualmente nas respectivas fases de planejamento e implementação.
- O diagrama de domínio de referência no repositório encontra-se em `docs/model_diagram.jpg` (correspondente à referência `docs/model-diagram.jpg` citada no tutorial).
- A aplicação web será responsiva para desktop e dispositivos móveis a partir dos mesmos componentes reutilizáveis, tomando os frames mobile do protótipo como referência de adaptação visual.
- Não haverá criação de contas públicas por autorregistro nesta entrega; o gerenciamento de usuários é realizado exclusivamente por `Admin` ou carga inicial do ambiente.
