# Sistema de Comandas

Sistema de comandas JavaFX para operação do salão, com domínio orientado a objetos e persistência local em JSON.

## Requisitos e execução

- JDK 17 ou superior (o projeto foi validado com JDK 21).
- Windows: `./mvnw.cmd clean test`
- Linux/macOS: `./mvnw clean test`
- Iniciar a interface JavaFX: `./mvnw.cmd javafx:run` (Windows) ou `./mvnw javafx:run` (Linux/macOS)

A GUI salva os dados em `data/comandas.json` dentro do diretório de execução do projeto. Na primeira inicialização, cria o arquivo com dados de demonstração; nas próximas, recupera cadastros, comandas, pedidos, pagamentos e auditoria. As alterações feitas pela interface são persistidas automaticamente, e o salvamento substitui o arquivo de forma atômica quando o sistema de arquivos permite. Repositórios em memória continuam sendo usados durante a execução; Jackson lê e grava o JSON local. JDBC não foi incluído.

## Interface

O painel **Salão** prioriza o fluxo diário: mesas em cards com estados visuais, seleção da mesa, resumo da comanda, inclusão rápida de produtos e ações de pagamento. A aba **Gestão** reúne cardápio, cadastros, relatórios e auditoria e fica disponível para GERENTE/ADMIN. As permissões continuam validadas pelos serviços, não apenas pela interface.

## Arquitetura
```text
src/main/java/com/comandas/
├── domain/{enums,exception,model}  # estados, exceções e invariantes do domínio
├── repository                     # contratos, repositórios em memória e JsonDatabase
├── service                        # autorização, casos de uso, relatórios e auditoria
├── seed                           # massa de demonstração
└── ui                             # interface JavaFX e estilo CSS, sem regras de negócio
src/test/java/com/comandas/service # testes de serviço e regras críticas
```

As entidades protegem estados e invariantes (valores monetários com `BigDecimal`, horários com `Instant`, coleções expostas como cópias imutáveis). Os serviços verificam os perfis autorizados. `ComandaService` serializa abertura por mesa e `CatalogoService` impede inativar mesa ocupada. `JsonDatabase` armazena snapshots de dados e relacionamentos no arquivo local. Os relatórios filtram por encerramento e incluem apenas comandas fechadas; agrupamentos usam matrícula/UUID.

### Cobertura de regras

- **RN-01/02/09**: `Mesa` valida número, localização, capacidade e inativação; `CatalogoService` verifica unicidade e bloqueia inativar mesa com comanda aberta.
- **RN-03/04/05**: abertura valida mesa/garçom ativos, usa lock por mesa; `Comanda` protege transições finais.
- **RN-06/07/15/16/18**: `Comanda`, `Pedido` e `ItemPedido` protegem estado aberto, cancelamento lógico, preço congelado, quantidade, produto ativo e cálculo dos totais.
- **RN-08/10/11/19/20/21**: `ComandaService` verifica perfis; `Comanda` e `Pagamento` validam motivo, pagamento único, valor exato, total não zero e invalidação de pagamento pendente após mudança do total.
- **RN-12/13**: `Cliente` valida CPF e consentimento; `InMemoryClienteRepository` impõe unicidade de CPF/e-mail.
- **RN-14/17**: `AuditoriaLog` não tem mutadores; serviços registram operações críticas e somente GERENTE/ADMIN podem alterar preço.
- **D-12 e permissões**: `RelatorioService` filtra comandas fechadas pelo período de encerramento, ignora pedidos cancelados e exige GERENTE/ADMIN.

## Roteiro de demonstração

1. Execute a aplicação; a tela inicial mostra mesas livres, ocupadas e inativas, além de comandas de exemplo abertas, fechadas e canceladas.
2. No seletor superior, escolha **GARCOM**. Selecione uma mesa livre e garçom ativo, abra uma comanda e lance um produto. Tente abrir outra comanda na mesma mesa: a ação é recusada.
3. Selecione **CAIXA** para registrar o pagamento pelo total exato, confirmá-lo e fechar a comanda. Tente fechar sem pagamento ou com total zero para ver as validações.
4. Selecione **GARCOM** e tente cancelar uma comanda: o serviço nega a ação. Selecione **GERENTE**, informe o motivo e confirme o cancelamento.
5. Como **GERENTE**, altere o preço de um produto. Um item já lançado conserva seu valor unitário original.
6. Na aba de cadastros, teste inativar uma mesa ocupada (bloqueado), criar mesas/clientes/garçons e inativar produto/garçom. A aba de relatórios exibe faturamento, vendas, desempenho e auditoria.
7. Execute os testes de concorrência e regras com `./mvnw.cmd clean test` (Windows) ou `./mvnw clean test` (Linux/macOS).
