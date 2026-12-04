# Complemento da Especificação — Avaliação 3

**Sistema:** Sistema de Comandas  
**Documento-base:** Especificação de Requisitos e Modelo de Dados — versão indicada no conteúdo: 1.2  
**Finalidade:** complementar a especificação com os artefatos de análise e projeto solicitados na Avaliação 3.  
**Base da análise:** estrutura e código do repositório consultados nesta revisão. Os estados “Implementado”, “Parcial” e “Não implementado” descrevem o código observado; não representam garantia de funcionamento fora dos limites indicados.

> Este arquivo é um complemento independente. O DOCX original não está presente no diretório do repositório, portanto seu conteúdo não foi sobrescrito. Antes da entrega, confira e padronize a versão: o nome do arquivo de origem informado anteriormente menciona 1.3, enquanto o título do conteúdo extraído indica 1.2.

## 1. Contexto, problema e escopo

Estabelecimentos que atendem por mesas precisam acompanhar quais mesas estão livres ou ocupadas, registrar os itens consumidos por cada mesa, preservar os preços praticados no momento do pedido e controlar a liquidação antes do fechamento. O sistema busca reduzir inconsistências de registro e oferecer uma visão organizada do atendimento, dos pagamentos e de relatórios gerenciais.

O Sistema de Comandas é uma aplicação desktop Java com interface JavaFX. O escopo implementado cobre cadastros de mesas, garçons, clientes e produtos; abertura e manutenção de comandas e pedidos; pagamento e fechamento; autenticação por perfil; relatórios e auditoria. Os dados são mantidos em repositórios em memória enquanto a aplicação está aberta e persistidos em snapshots JSON locais.

**Fronteira do sistema:** a aplicação opera em uma instalação local, sem serviço remoto ou banco de dados compartilhado. Não fazem parte do escopo atual pagamentos parciais/divididos, integração com adquirente ou PIX, emissão fiscal, sincronização entre dispositivos, exportação de relatórios ou criptografia em repouso dos dados pessoais.

**Problema tratado:** manter o vínculo consistente entre mesa, garçom, pedidos, itens e pagamento durante o atendimento, impedindo mais de uma comanda aberta por mesa dentro da instância da aplicação e evitando que alterações posteriores no cardápio modifiquem o preço histórico dos itens.

## 2. Atores

| Ator | Objetivo e permissões principais |
|---|---|
| Garçom | Abrir comandas em mesas ativas, lançar pedidos e itens, alterar quantidades, remover itens e cancelar pedidos enquanto a comanda estiver aberta. |
| Caixa | Registrar e confirmar pagamentos e fechar comandas liquidadas. |
| Gerente | Administrar cadastros e acessos, alterar preços, cancelar comandas, consultar relatórios e auditoria; também pode executar operações operacionais autorizadas. |
| Administrador | Executar as operações gerenciais autorizadas e administrar o acesso ao sistema. |
| Cliente | Não interage diretamente com a aplicação. Pode ser associado opcionalmente a uma comanda e acumular pontos quando a comanda é fechada. |

## 3. Diagrama de casos de uso

```mermaid
flowchart LR
    Garcom[Garçom]
    Caixa[Caixa]
    Gerente[Gerente]
    Admin[Administrador]
    Cliente[Cliente]

    subgraph Sistema["Sistema de Comandas"]
        UC1((Gerenciar cadastros))
        UC2((Abrir comanda))
        UC3((Lançar e manter pedidos))
        UC4((Registrar pagamento e fechar))
        UC5((Cancelar comanda))
        UC6((Consultar relatórios e auditoria))
        UC7((Associar cliente e acumular pontos))
    end

    Garcom --> UC2
    Garcom --> UC3
    Caixa --> UC4
    Gerente --> UC1
    Gerente --> UC2
    Gerente --> UC3
    Gerente --> UC4
    Gerente --> UC5
    Gerente --> UC6
    Admin --> UC1
    Admin --> UC2
    Admin --> UC3
    Admin --> UC4
    Admin --> UC5
    Admin --> UC6
    Cliente -. "associação opcional; sem acesso direto" .-> UC7
    UC2 -.-> UC7
    UC4 -. "crédito após fechamento" .-> UC7
```

## 4. Descrição dos casos de uso

### UC-01 — Gerenciar cadastros

| Campo | Descrição |
|---|---|
| Atores | Gerente ou Administrador |
| Objetivo | Manter os dados necessários para a operação do salão e do cardápio. |
| Pré-condições | Usuário autenticado com perfil Gerente ou Administrador. |
| Fluxo principal | 1. O ator seleciona o módulo de cadastros. 2. Informa os dados da mesa, garçom, cliente ou produto. 3. O serviço valida os dados e regras de unicidade aplicáveis. 4. O cadastro é incluído e fica disponível aos fluxos operacionais. |
| Fluxos alternativos | A1. Dados inválidos ou identificador duplicado: a operação é rejeitada e a interface informa o erro. A2. Para mesa, garçom ou produto, o ator solicita inativação lógica; o registro permanece para preservar vínculos históricos. A3. Alterar preço de produto é permitido e auditado; edição completa de todos os campos do produto e edição de mesa não estão disponíveis no fluxo atual. |
| Pós-condições | Cadastro válido disponível, ou registro inativado sem exclusão física. |
| Regras relacionadas | RN-01, RN-02, RN-09, RN-12, RN-13. |

### UC-02 — Abrir comanda

| Campo | Descrição |
|---|---|
| Atores | Garçom, Gerente ou Administrador |
| Objetivo | Iniciar o atendimento de uma mesa com um garçom responsável. |
| Pré-condições | Usuário autenticado; mesa e garçom cadastrados e ativos. |
| Fluxo principal | 1. O ator seleciona uma mesa livre. 2. Seleciona o garçom responsável. 3. Opcionalmente associa um cliente cadastrado. 4. O serviço valida os estados ativos e verifica que não existe outra comanda aberta para a mesa. 5. O sistema cria a comanda no estado ABERTA e registra a abertura na auditoria. |
| Fluxos alternativos | A1. Mesa ou garçom inativo/inexistente: a abertura é recusada. A2. Já existe comanda aberta para a mesa: a abertura é recusada. A3. Outro pedido concorrente tenta abrir a mesma mesa na mesma instância: a sincronização por mesa permite somente uma abertura. |
| Pós-condições | Comanda ABERTA associada a mesa e garçom, com cliente opcional. |
| Regras relacionadas | RN-03, RN-04, RN-05, RN-08, RN-13. |

### UC-03 — Lançar e manter pedidos

| Campo | Descrição |
|---|---|
| Atores | Garçom, Gerente ou Administrador |
| Objetivo | Registrar o consumo da mesa e manter os itens enquanto a comanda estiver aberta. |
| Pré-condições | Usuário autenticado; comanda ABERTA; produto ativo para inclusão. |
| Fluxo principal | 1. O ator seleciona a comanda. 2. Cria ou escolhe um pedido ativo. 3. Seleciona produto e quantidade. 4. O sistema cria o item com o preço atual do produto copiado para o item. 5. O total é recalculado a partir dos itens de pedidos ativos. |
| Fluxos alternativos | A1. Produto inativo: inclusão recusada. A2. Quantidade inválida ou item inexistente: alteração recusada. A3. O ator altera quantidade, remove item ou cancela pedido; o total passa a refletir os itens ativos. A4. Se houver pagamento PENDENTE e o total mudar, ele é cancelado e deverá ser registrado novamente. A5. Comanda FECHADA ou CANCELADA: mutações são recusadas. |
| Pós-condições | Itens mantidos na comanda ABERTA; preços históricos preservados; total calculável. |
| Regras relacionadas | RN-06, RN-07, RN-15, RN-16. |

### UC-04 — Registrar pagamento e fechar comanda

| Campo | Descrição |
|---|---|
| Atores | Caixa, Gerente ou Administrador |
| Objetivo | Registrar o recebimento integral e encerrar a comanda. |
| Pré-condições | Usuário autenticado; comanda ABERTA; comanda contém itens e total maior que zero. |
| Fluxo principal | 1. O ator consulta o total atual. 2. Seleciona a forma de pagamento aceita pelo sistema e registra o valor exato. 3. O pagamento é criado como PENDENTE. 4. O ator confirma o recebimento. 5. O sistema valida que o pagamento continua igual ao total e o marca PAGO. 6. O ator fecha a comanda. 7. O sistema valida o pagamento PAGO pelo total exato, registra o encerramento e, se houver cliente, credita pontos de fidelidade. |
| Fluxos alternativos | A1. Valor diferente do total: pagamento recusado. A2. Total mudou antes da confirmação: pagamento pendente é cancelado; é necessário registrar outro. A3. Pagamento não está PAGO, comanda sem itens ou já encerrada: fechamento recusado. |
| Pós-condições | Comanda FECHADA, pagamento PAGO e instante de encerramento registrado; pontos creditados uma única vez no fluxo de fechamento quando aplicável. |
| Regras relacionadas | RN-05, RN-10, RN-11, RN-16. |

### UC-05 — Cancelar comanda e consultar gestão

| Campo | Descrição |
|---|---|
| Atores | Gerente ou Administrador |
| Objetivo | Cancelar uma comanda aberta ou consultar informações gerenciais permitidas. |
| Pré-condições | Usuário autenticado com perfil Gerente ou Administrador. |
| Fluxo principal | 1. Para cancelar, o ator seleciona uma comanda ABERTA e informa o motivo. 2. O serviço valida o perfil e o motivo. 3. A comanda passa a CANCELADA e o evento é registrado em auditoria. 4. Para consulta gerencial, o ator informa um intervalo e solicita faturamento, desempenho, produtos mais vendidos, faturamento por cliente ou auditoria. |
| Fluxos alternativos | A1. Motivo vazio ou comanda em estado final: cancelamento recusado. A2. Período inválido: relatório recusado. A3. Caminhos diretos de leitura de alguns serviços/repositórios não têm a mesma proteção de perfil dos métodos gerenciais; essa lacuna deve ser corrigida antes de tratar a camada de serviço como fronteira de segurança completa. |
| Pós-condições | Comanda cancelada com motivo e auditoria, ou resultado de consulta disponibilizado ao ator autorizado. |
| Regras relacionadas | RN-05, RN-08, RN-14; RF-23 a RF-27. |

## 5. Diagrama de classes de domínio

O diagrama representa as principais entidades e associações persistidas. Serviços e repositórios aparecem para explicitar as responsabilidades da arquitetura.

```mermaid
classDiagram
    class Usuario {
      UUID id
      String nome
      String login
      PerfilUsuario perfil
      boolean ativo
      Credencial credencial
    }
    class Mesa {
      int numero
      int capacidade
      String localizacao
      boolean ativo
    }
    class Garcom {
      String matricula
      String nome
      String telefone
      Turno turno
      boolean ativo
    }
    class Cliente {
      UUID id
      String cpf
      String nome
      String telefone
      String email
      boolean consentimentoLgpd
      int pontosFidelidade
    }
    class Produto {
      UUID id
      String nome
      String descricao
      CategoriaProduto categoria
      BigDecimal preco
      boolean ativo
    }
    class Comanda {
      UUID id
      StatusComanda status
      Instant abertaEm
      Instant encerradaEm
      String motivoCancelamento
      calcularTotal()
      fechar()
      cancelar(motivo)
    }
    class Pedido {
      UUID id
      StatusPedido status
      Instant criadoEm
    }
    class ItemPedido {
      UUID id
      int quantidade
      BigDecimal valorUnitario
      calcularSubtotal()
    }
    class Pagamento {
      UUID id
      FormaPagamento forma
      BigDecimal valor
      SituacaoPagamento situacao
      Instant registradoEm
    }
    class AuditoriaLog {
      UUID id
      Instant quando
      String entidade
      String acao
      String resumo
    }
    class ComandaService
    class CatalogoService
    class RelatorioService
    class JsonDatabase

    Usuario "1" <-- "0..1" Garcom : conta
    Mesa "1" <-- "0..*" Comanda : mesa
    Garcom "1" <-- "0..*" Comanda : responsavel
    Cliente "0..1" <-- "0..*" Comanda : cliente opcional
    Comanda "1" *-- "0..*" Pedido : pedidos
    Pedido "1" *-- "0..*" ItemPedido : itens
    Produto "1" <-- "0..*" ItemPedido : produto e preco copiado
    Comanda "1" *-- "0..1" Pagamento : pagamento
    Usuario "1" <-- "0..*" AuditoriaLog : autor
    ComandaService ..> Comanda
    ComandaService ..> Mesa
    ComandaService ..> Garcom
    ComandaService ..> Produto
    CatalogoService ..> Mesa
    CatalogoService ..> Garcom
    CatalogoService ..> Cliente
    CatalogoService ..> Produto
    RelatorioService ..> Comanda
    RelatorioService ..> AuditoriaLog
    JsonDatabase ..> Usuario
    JsonDatabase ..> Comanda
    JsonDatabase ..> AuditoriaLog
```

**Observação sobre persistência:** as associações acima são referências reconstruídas pela aplicação a partir do JSON. Não são chaves estrangeiras de um banco relacional.

## 6. Diagramas de sequência

### SD-01 — Abrir comanda e lançar item

```mermaid
sequenceDiagram
    actor Garcom
    participant UI as JavaFX
    participant Sessao as SessaoService
    participant CS as ComandaService
    participant MesaRepo as MesaRepository
    participant GarcomRepo as GarcomRepository
    participant CmdRepo as ComandaRepository
    participant Dom as Comanda
    participant ProdutoRepo as ProdutoRepository

    Garcom->>UI: Seleciona mesa, garçom e cliente opcional
    UI->>CS: abrir(numeroMesa, matricula, cliente)
    CS->>Sessao: exigir(GARCOM, GERENTE, ADMIN)
    Sessao-->>CS: sessão autorizada
    CS->>MesaRepo: buscar(numeroMesa)
    CS->>GarcomRepo: buscar(matricula)
    CS->>CmdRepo: listar comandas abertas da mesa
    alt mesa e garçom ativos, sem comanda aberta
        CS->>Dom: criar comanda ABERTA
        CS->>CmdRepo: salvar(comanda)
        CS-->>UI: comanda criada
        Garcom->>UI: Seleciona produto e quantidade
        UI->>CS: adicionarItem(comandaId, pedidoId, produtoId, quantidade)
        CS->>Sessao: exigir(GARCOM, GERENTE, ADMIN)
        CS->>ProdutoRepo: buscar(produtoId)
        CS->>Dom: adicionarItem(pedidoId, produto, quantidade)
        Note over Dom: Item congela o preço atual do produto
        CS-->>UI: item adicionado; total recalculável
    else mesa/garçom inválido ou mesa já ocupada
        CS-->>UI: rejeitar operação com erro de regra
    end
```

### SD-02 — Confirmar pagamento e fechar

```mermaid
sequenceDiagram
    actor Caixa
    participant UI as JavaFX
    participant Sessao as SessaoService
    participant CS as ComandaService
    participant Dom as Comanda
    participant Pag as Pagamento

    Caixa->>UI: Seleciona forma e valor igual ao total exibido
    UI->>CS: registrarPagamento(comandaId, forma, valor)
    CS->>Sessao: exigir(CAIXA, GERENTE, ADMIN)
    CS->>Dom: registrarPagamento(pagamento)
    Dom->>Dom: validar comanda ABERTA e valor exato
    Dom-->>CS: pagamento PENDENTE
    CS-->>UI: pagamento registrado
    Caixa->>UI: Confirma recebimento
    UI->>CS: confirmarPagamento(comandaId)
    CS->>Sessao: exigir(CAIXA, GERENTE, ADMIN)
    CS->>Dom: obter pagamento e recalcular total
    alt pagamento pendente ainda corresponde ao total
        CS->>Pag: confirmar(usuarioAtual)
        CS-->>UI: pagamento PAGO
        Caixa->>UI: Fecha comanda
        UI->>CS: fechar(comandaId)
        CS->>Sessao: exigir(CAIXA, GERENTE, ADMIN)
        CS->>Dom: fechar()
        Dom->>Dom: validar itens, estado PAGO e valor exato
        CS-->>UI: comanda FECHADA
    else total mudou ou pagamento inválido
        CS->>Pag: cancelar pagamento pendente
        CS-->>UI: rejeitar e solicitar novo pagamento
    end
```

## 7. Arquitetura e justificativas

| Camada | Componentes observados | Responsabilidade e justificativa |
|---|---|---|
| Apresentação | JavaFX (`SistemaComandasApplication`, `SistemaComandasApp`) e CSS | Apresentar salão, cadastros e relatórios; encaminhar ações aos serviços. Evita concentrar as regras de domínio na interface. |
| Aplicação/serviços | `ComandaService`, `CatalogoService`, `RelatorioService`, `SessaoService` | Coordenar casos de uso, aplicar permissões nos métodos protegidos e conectar domínio a repositórios. Existem caminhos de leitura que precisam de revisão de autorização. |
| Domínio | Entidades `Comanda`, `Pedido`, `ItemPedido`, `Pagamento`, `Mesa`, `Garcom`, `Cliente`, `Produto`, `Usuario` e `AuditoriaLog` | Manter estados e invariantes; usar `BigDecimal` para valores monetários e `Instant` para instantes. |
| Repositórios | Interfaces e implementações `InMemory*Repository` | Isolar operações de acesso e manter objetos em memória durante a execução. Unicidade e integridade são aplicadas pela aplicação, não por constraints SQL. |
| Persistência | `JsonDatabase` e arquivo local `data/comandas.json` | Restaurar entidades na inicialização e gravar snapshots JSON. A gravação usa arquivo temporário e tenta movimento atômico, com fallback não atômico. |

**Justificativa da solução atual:** a arquitetura desktop e os repositórios em memória simplificam a execução local e mantêm separadas interface, regras e armazenamento. O JSON facilita instalação sem servidor de banco. Em contrapartida, a solução não oferece transações ACID entre processos, sincronização entre máquinas, disponibilidade remota nem criptografia em repouso dos dados pessoais. O bloqueio de abertura de mesa é restrito à instância Java em execução.

**Visão de implantação:** um processo JavaFX executa interface, serviços, domínio e repositórios no mesmo computador; o arquivo JSON é armazenado no diretório de execução. Não há servidor, API remota ou SGBD na arquitetura observada.

## 8. Protótipo conceitual da interface

Os quadros abaixo documentam a organização funcional observada na aplicação; não são capturas de tela nem propõem funcionalidades ausentes.

### Tela Salão

```text
+------------------------------------------------------------------+
| Sistema de Comandas                         Usuário: [nome/perfil]|
| [Salão] [Gestão - disponível conforme perfil]                    |
+------------------------------------------------------------------+
| Mesas                                                            |
| [Mesa 01 - LIVRE] [Mesa 02 - OCUPADA] [Mesa 03 - INATIVA]        |
|                                                                  |
| Mesa selecionada: [número]  Garçom: [seleção]  Cliente: [opcional]|
| [Abrir comanda]                                                   |
+------------------------------------------------------------------+
| Comanda selecionada: [estado]     Total parcial: [R$]             |
| Produtos: [seleção] Quantidade: [n] [Adicionar]                   |
| Itens/pedidos: [lista de itens e valores históricos]              |
| Ações conforme estado/perfil: [Pagamento] [Fechar] [Cancelar]*    |
+------------------------------------------------------------------+
| * Cancelamento de comanda exige Gerente/Administrador e motivo.  |
+------------------------------------------------------------------+
```

### Gestão

```text
+------------------------------------------------------------------+
| Gestão                                                            |
| [Cardápio] [Mesas] [Funcionários] [Clientes] [Relatórios]         |
| [Auditoria]                                                       |
+------------------------------------------------------------------+
| Conteúdo do módulo selecionado                                    |
| Cadastros: formulário e lista; inativação lógica quando aplicável |
| Relatórios: período + resultado conforme método disponível        |
| Auditoria: lista de ações registradas                             |
+------------------------------------------------------------------+
```

**Limites visíveis a preservar no protótipo:** filtros dedicados por estado de mesa, busca de clientes, edição cadastral de mesa, edição completa de produto, alteração de cliente após abertura e exportação de relatórios não devem aparecer como funções concluídas. A seleção de cliente ocorre na abertura da comanda.

## 9. Matriz de rastreabilidade

### 9.1 Requisitos funcionais

| Requisito | Caso de uso | Elementos de projeto/código relacionados | Estado observado |
|---|---|---|---|
| RF-01 Cadastrar mesa | UC-01 | `Mesa`, `CatalogoService` | Implementado |
| RF-02 Editar mesa | UC-01 | `Mesa` | Não implementado; dados cadastrais imutáveis após cadastro |
| RF-03 Inativar mesa | UC-01 | `CatalogoService`, `Mesa` | Implementado |
| RF-04 Exibir estado e filtrar mesas | UC-02 | UI JavaFX, estado derivado da mesa/comanda | Parcial; cards/estados existem, filtro dedicado não |
| RF-05 Cadastrar garçom | UC-01 | `Garcom`, `Usuario`, `CatalogoService` | Implementado no fluxo de cadastro de funcionário |
| RF-06 Inativar garçom | UC-01 | `CatalogoService`, `Garcom`, `Usuario` | Implementado |
| RF-07 Cadastrar cliente | UC-01 | `Cliente`, `ClienteRepository`, `CatalogoService` | Implementado com validações descritas na especificação |
| RF-08 Buscar cliente por CPF/nome | UC-01 | UI JavaFX | Não implementado; listagem não equivale à busca |
| RF-09 Cadastrar produto | UC-01 | `Produto`, `CatalogoService` | Implementado |
| RF-10 Alterar dados de produto | UC-01 | `Produto`, `CatalogoService` | Parcial; preço auditado, edição completa não disponível no fluxo de serviço/interface |
| RF-11 Inativar produto | UC-01 | `CatalogoService`, `Produto` | Implementado |
| RF-12 Abrir comanda | UC-02 | `ComandaService.abrir`, `Comanda`, `Mesa`, `Garcom` | Implementado com validações de atividade e ocupação |
| RF-13 Associar/trocar cliente | UC-02 | `Comanda`, `ComandaService.abrir` | Parcial; cliente opcional na abertura, sem troca posterior |
| RF-14 Consultar comanda e total | UC-02/UC-03 | `Comanda`, `Pedido`, UI JavaFX | Implementado |
| RF-15 Fechar comanda | UC-04 | `ComandaService.fechar`, `Comanda.fechar`, `Pagamento` | Implementado com pagamento PAGO pelo valor exato |
| RF-16 Cancelar comanda | UC-05 | `ComandaService.cancelar`, `Comanda.cancelar` | Implementado com motivo e perfil gerencial |
| RF-17 Criar pedido | UC-03 | `Comanda.adicionarPedido`, `Pedido` | Implementado para comanda aberta |
| RF-18 Adicionar item com preço vigente | UC-03 | `Comanda.adicionarItem`, `ItemPedido` | Implementado; preço é copiado ao item |
| RF-19 Remover/alterar quantidade | UC-03 | `Comanda`, `Pedido`, `ItemPedido` | Implementado para comanda aberta |
| RF-20 Cancelar pedido | UC-03 | `Comanda.cancelarPedido`, `Pedido` | Implementado; total ignora pedido cancelado |
| RF-21 Registrar pagamento | UC-04 | `ComandaService.registrarPagamento`, `Pagamento` | Implementado; um pagamento por vez |
| RF-22 Confirmar pagamento | UC-04 | `ComandaService.confirmarPagamento`, `Pagamento` | Implementado; pendente precisa corresponder ao total |
| RF-23 Relatório de faturamento | UC-05 | `RelatorioService.faturamento` | Implementado para comandas fechadas no período |
| RF-24 Produtos mais vendidos por valor/exportação | UC-05 | `RelatorioService.produtosMaisVendidos` | Parcial; quantidade disponível, valor por produto e exportação ausentes |
| RF-25 Desempenho de vendas por garçom | UC-05 | `RelatorioService.desempenhoGarcom` | Implementado, agrupado por matrícula |
| RF-26 Login e autorização por perfil | Todos | `SessaoService` e serviços | Parcial; há caminhos de leitura que contornam a proteção aplicada nos métodos gerenciais |
| RF-27 Consulta de auditoria | UC-05 | `RelatorioService.auditoria`, `AuditoriaLog`, repositório | Parcial; registra ações críticas selecionadas, não toda escrita/diff; exposição direta do repositório requer revisão |

### 9.2 Requisitos não funcionais

| Requisito | Elemento/decisão rastreável | Estado observado / limite |
|---|---|---|
| RNF-01 Integridade | Entidades, serviços e repositórios Java | Validações aplicacionais; sem constraints de SGBD |
| RNF-02 Concorrência | `ComandaService.abrir` e locks por mesa | Restrita à instância Java; sem coordenação entre processos |
| RNF-03 Transacionalidade | `JsonDatabase` e operações de domínio | Snapshot local; sem transação ACID multi-entidade |
| RNF-04 Segurança de acesso | `SessaoService` e serviços | Hash PBKDF2/salt; proteção de leitura não uniforme em todos os caminhos |
| RNF-05 Segredos | Credenciais e JSON | Senhas não são gravadas em texto puro; dados pessoais permanecem legíveis no arquivo local |
| RNF-06 Comunicação | Implantação local | Sem comunicação de rede ou banco remoto; TLS remoto não se aplica |
| RNF-07 Auditabilidade | `AuditoriaLog` e serviços | Ações críticas selecionadas; não captura automaticamente todas as alterações |
| RNF-08 Privacidade | `Cliente`, consentimento e JSON | Consentimento registrado; sem criptografia em repouso dos dados pessoais |
| RNF-09 Desempenho | Repositórios em memória | Não há meta ou benchmark documentado |
| RNF-10 Disponibilidade | Aplicação desktop e arquivo local | Sem reconexão, alta disponibilidade ou escala horizontal |
| RNF-11 Usabilidade/padronização | Modelo Java e JSON | Estruturas Java/JSON; convenções de coluna SQL não se aplicam |
| RNF-12 Consistência | `Comanda.calcularTotal` | Total recalculado sob demanda, sem trigger ou valor total persistido |
| RNF-13 Manutenibilidade | `JsonDatabase` | Escrita temporária e tentativa de movimento atômico; evolução retrocompatível do schema não formalizada |
| RNF-14 Testabilidade | Testes JUnit 5 existentes | Cobrem domínio/serviços/persistência; não cobrem banco SQL. Suíte não executada nesta complementação. |
| RNF-15 Portabilidade | `pom.xml`, README e execução JavaFX | O repositório declara `maven.compiler.release=17` e README pede JDK 17+; isso diverge da exigência Java 25+ citada no texto-base e requer decisão/normalização. |

## 10. Pendências de consistência editorial

1. **Versão documental:** alinhar título e nome do DOCX (1.2 versus 1.3).
2. **Versão de Java:** decidir se o requisito de entrega é Java 17+ ou Java 25+. O código/configuração observados usam release 17 e o README indica JDK 17+; não descrever Java 25 como requisito atendido sem alterar e validar o projeto.
3. **RF-10:** distinguir alteração de preço disponível e auditada de edição geral do produto. O complemento registra a capacidade parcial, não a ausência total de edição em toda camada.
4. **RF-26/RNF-04:** registrar que a autorização existe nos métodos operacionais protegidos, mas confirmar e corrigir os pontos de leitura direta identificados antes de afirmar proteção completa por serviço.
5. **Status de testes:** evitar reutilizar como resultado atual a contagem ou aprovação histórica do DOCX; a suíte não foi executada durante esta complementação.
6. **Protótipo e rastreabilidade:** manter nos artefatos visuais apenas fluxos existentes e vincular cada requisito a caso de uso, modelo/serviço e estado real.

