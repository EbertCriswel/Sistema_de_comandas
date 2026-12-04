# Sistema de Comandas

Sistema de comandas JavaFX para operação do salão, com domínio orientado a objetos e persistência local em JSON.

## Requisitos e execução

- JDK 17 ou superior (o projeto foi validado com JDK 21).
- Windows: `./mvnw.cmd clean test`
- Linux/macOS: `./mvnw clean test`
- Iniciar a interface JavaFX no Windows: `.\mvnw.cmd javafx:run` (ou `./mvnw javafx:run` em Linux/macOS).
- No IntelliJ, recarregue o projeto Maven e execute `com.comandas.ui.SistemaComandasApp` como aplicação modular. Evite iniciar `SistemaComandasApplication` diretamente no classpath; isso causa o aviso de configuração JavaFX do módulo unnamed.
- Se perdeu a senha local do gerente, feche o app e inicie no PowerShell com `$env:COMANDAS_RECUPERAR_ACESSO='true'; .\mvnw.cmd javafx:run`. Escolha o gerente, defina uma senha nova e, ao concluir, feche e remova a variável com `Remove-Item Env:COMANDAS_RECUPERAR_ACESSO`. Esse modo redefine a credencial do gerente selecionado sem apagar comandas/cadastros e exige acesso ao computador onde o JSON está salvo.

A GUI salva os dados em `data/comandas.json` dentro do diretório de execução do projeto. Na primeira inicialização, cria o arquivo com dados de demonstração; nas próximas, recupera cadastros, comandas, pedidos, pagamentos e auditoria. As alterações feitas pela interface são persistidas automaticamente, e o salvamento substitui o arquivo de forma atômica quando o sistema de arquivos permite. Repositórios em memória continuam sendo usados durante a execução; Jackson lê e grava o JSON local. JDBC não foi incluído.

## Interface

O primeiro acesso solicita que um GERENTE/ADMIN ativo defina uma senha e entra diretamente no sistema. O login aparece junto ao nome do gerente na configuração inicial. Depois, cada funcionário entra com seu login e senha; GERENTE/ADMIN pode criar contas e redefinir senhas em **Gestão > Cadastros > Funcionários**. Para cadastrar um garçom, selecione **GARÇOM** e preencha nome, login, senha inicial (e confirmação), matrícula, telefone e turno no mesmo formulário. Entregue ao garçom o login e a senha definida; se ele esquecer, selecione sua conta na tabela e use **Redefinir senha**. Ao inativar a conta ou o garçom, o acesso dele também é bloqueado. As credenciais usam hash PBKDF2 com salt aleatório, nunca texto puro. As permissões também são validadas pelos serviços, não apenas pela interface.

O painel **Salão** prioriza o fluxo diário: mesas em cards com estados visuais, seleção da mesa, resumo da comanda, inclusão rápida de produtos e ações de pagamento. A aba **Gestão** reúne cardápio, cadastros, relatórios e auditoria e fica disponível para GERENTE/ADMIN. Clientes são opcionais ao abrir uma comanda; clientes associados acumulam 1 ponto por real completo somente após o fechamento, sem resgate nesta versão.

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
- **RN-22/23/24**: novos clientes e garçons exigem telefone válido; produtos registram descrição/categoria; pontos são creditados após fechar e ficam auditados.
- **RN-25/26/27**: login obrigatório, senha protegida com PBKDF2 e salt, primeiro acesso e gestão de contas restritos a GERENTE/ADMIN.
- **D-12 e permissões**: `RelatorioService` filtra comandas fechadas pelo período de encerramento, ignora pedidos cancelados e exige GERENTE/ADMIN.

## Roteiro de demonstração

1. Execute a aplicação com `.\mvnw.cmd javafx:run`. No primeiro acesso, escolha um gerente/administrador e configure uma senha com pelo menos 8 caracteres; a aplicação entra automaticamente.
2. Crie funcionários em **Gestão > Cadastros > Funcionários**. Para cada garçom, preencha os dados de acesso e de equipe na mesma tela; para caixa/gerência, escolha o perfil correspondente e defina login e senha.
3. Na aba **Salão**, selecione uma mesa livre e um garçom, associe opcionalmente um cliente e abra a comanda. Lance produtos; tente abrir outra comanda na mesma mesa para ver a validação.
4. Entre com perfil **CAIXA** para registrar o pagamento pelo total exato, confirmá-lo e fechar a comanda. Cliente vinculado recebe pontos ao concluir o fechamento.
5. Entre com perfil **GARCOM** e tente cancelar uma comanda: o serviço nega a ação. Como **GERENTE**, informe o motivo e confirme o cancelamento.
6. Como **GERENTE**, altere o preço de um produto. Um item já lançado conserva seu valor unitário original. Relatórios mostram faturamento, vendas, desempenho e auditoria.
7. Execute os testes de concorrência e regras com `.\mvnw.cmd clean test` (Windows) ou `./mvnw clean test` (Linux/macOS).
