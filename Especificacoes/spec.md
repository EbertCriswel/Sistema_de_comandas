# Especificação — Sistema de Comandas (v1.2)

Java puro (POO) com GUI de demonstração. Esta especificação é a fonte única de requisitos do projeto.

**Como ler este documento**
- Seções 1 a 5: requisitos permanentes. Valem para qualquer tarefa.
- Seção 6: roteiro de construção inicial. Use apenas ao criar o projeto do zero ou partes grandes dele.
- Seção 7: decisões já tomadas e pontos em aberto.

---

## 1. Objetivo e restrições arquiteturais

Construir um sistema funcional, limpo, modular e testável contendo:

1. **Domínio, regras de negócio e persistência** em Java puro, sem Spring e sem frameworks web.
2. **GUI de demonstração** simples, limpa e responsiva, focada em mostrar as regras funcionando.
3. **Persistência adaptável**: repositórios em memória (padrão, com dados iniciais) e suporte opcional a PostgreSQL/JDBC via variável de ambiente `DATABASE_URL`. O sistema nunca deve falhar por não haver banco configurado.

Restrições obrigatórias:

- Java 21 (mínimo 17). Sem Spring Boot nem ecossistema Spring.
- Orientação a objetos real: encapsulamento forte, invariantes protegidas dentro das entidades, enums de domínio, interfaces para repositórios e exceções de domínio específicas.
- Camadas: `domain`, `repository`, `service`, `seed`, `ui`.
- Sentido das dependências: `ui` -> `service` -> `domain`; `repository` depende de `domain`. O `domain` não conhece repositórios, serviços nem UI.
- Nunca hardcodar credenciais ou segredos. Ler configuração com `System.getenv(...)`.
- Valores monetários: `BigDecimal`, escala 2, `RoundingMode.HALF_UP`. Nunca `double`/`float`.
- Datas e horas: `Instant`.

---

## 2. Glossário e estados (CAIXA ALTA)

| Enum | Valores |
|---|---|
| `PerfilUsuario` | `GARCOM`, `CAIXA`, `GERENTE`, `ADMIN` |
| `StatusComanda` | `ABERTA`, `FECHADA`, `CANCELADA` |
| `StatusPedido` | `ATIVO`, `CANCELADO` |
| `FormaPagamento` | `PIX`, `CARTAO`, `DINHEIRO` |
| `SituacaoPagamento` | `PENDENTE`, `PAGO`, `CANCELADO` |
| `Turno` | `MANHA`, `TARDE`, `NOITE`, `MADRUGADA` |

**Estado de exibição da mesa** (`LIVRE`, `OCUPADA`, `INATIVA`) é **derivado**, não armazenado:
- `INATIVA`: `ativo == false`.
- `OCUPADA`: ativa e com uma comanda `ABERTA`.
- `LIVRE`: ativa e sem comanda `ABERTA`.

---

## 3. Modelo de domínio

Identificadores: `UUID` para `Usuario`, `Cliente`, `Produto`, `Comanda`, `Pedido`, `ItemPedido`, `Pagamento` e `AuditoriaLog`. `Mesa` é identificada pelo `numero`; `Garcom` pela `matricula`.

| Entidade | Atributos principais |
|---|---|
| `Usuario` | `id`, `nome`, `login` (único), `perfil`, `ativo` |
| `Mesa` | `numero`, `localizacao`, `capacidade`, `ativo` |
| `Garcom` | `matricula` (única), `nome`, `turno`, `ativo`, `usuario` (obrigatório, com perfil `GARCOM`) |
| `Cliente` | `id`, `nome`, `cpf`, `email`, `consentimentoLgpd`, `dataConsentimento` |
| `Produto` | `id`, `nome`, `preco`, `ativo` |
| `Comanda` | `id`, `mesa`, `garcom`, `cliente` (opcional), `status`, `pedidos`, `pagamento` (opcional), `abertaEm`, `encerradaEm`, `motivoCancelamento` |
| `Pedido` | `id`, `status`, `itens`, `criadoEm` |
| `ItemPedido` | `id`, `produto`, `quantidade`, `valorUnitario` (congelado) |
| `Pagamento` | `id`, `forma`, `valor`, `situacao`, `registradoPor`, `registradoEm` |
| `AuditoriaLog` | `id`, `quando`, `usuario`, `entidade`, `entidadeId`, `acao`, `resumo` |

---

## 4. Regras de negócio

### 4.1 Mesa, Garçom, Produto e Cliente

- **RN-01**: `Mesa` tem número inteiro único `> 0`. Não permitir duplicação.
- **RN-02**: `Mesa` exige localização não vazia (`trim()`) e capacidade `> 0`.
- **RN-09**: `Mesa`, `Produto` e `Garcom` são inativados logicamente (`ativo = false`). Não há exclusão física destrutiva. Uma `Mesa` com comanda `ABERTA` não pode ser inativada.
- **RN-12**: `Cliente` exige CPF de 11 dígitos numéricos (único) e e-mail único e válido. A validação de CPF deve incluir os dígitos verificadores.
- **RN-13**: `Cliente` exige `consentimentoLgpd == true` e registra a data/hora do consentimento (`Instant`) no cadastro.
- **RN-17**: `Produto` exige nome não vazio e preço `> 0`. Alterar o preço exige perfil `GERENTE` ou `ADMIN` e gera auditoria.

### 4.2 Comanda

- **RN-03**: Abrir `Comanda` exige `Mesa` ativa e `Garcom` ativo.
- **RN-04**: Uma `Mesa` tem no máximo uma `Comanda` `ABERTA`. Garantir no serviço com lock/sincronização por mesa, e não apenas com verificação simples.
- **RN-05**: Ciclo de vida: `ABERTA` -> `FECHADA` ou `CANCELADA`. `FECHADA` e `CANCELADA` são finais (sem reabertura).
- **RN-06**: Bloquear inclusão, alteração ou remoção de `Pedido` e `ItemPedido` quando a comanda não estiver `ABERTA`. Remover um pedido significa mudar seu status para `CANCELADO`.
- **RN-07**: `ItemPedido` congela `valorUnitario` no momento da inclusão. Alterar o preço do `Produto` depois não altera itens existentes.
- **RN-08**: Cancelar `Comanda` exige `motivoCancelamento` não vazio e usuário responsável com perfil `GERENTE` ou `ADMIN`. Ao cancelar, um pagamento `PENDENTE` existente passa para `CANCELADO`.
- **RN-15**: Subtotal do `ItemPedido` = `quantidade * valorUnitario` (escala 2, `HALF_UP`). `quantidade` é inteira e `> 0`.
- **RN-16**: Total da `Comanda` = soma dos subtotais dos itens de pedidos `ATIVO`.
- **RN-18**: Só se pode adicionar item de `Produto` ativo.

### 4.3 Pagamento e fechamento

- **RN-10**: Fechar `Comanda` (`ABERTA` -> `FECHADA`) exige pagamento vinculado com situação `PAGO` e valor **igual** ao total da comanda. Não há pagamento parcial nem troco na v1.2.
- **RN-11**: Relação 1:1 entre `Comanda` e `Pagamento`.
- **RN-19**: Não é possível fechar comanda com total igual a zero (sem itens em pedidos `ATIVO`). Se for o caso, a saída é cancelar.
- **RN-20**: Registrar e confirmar pagamento exige perfil `CAIXA`, `GERENTE` ou `ADMIN`. O pagamento é criado `PENDENTE` e passa a `PAGO` na confirmação, com `registradoPor` preenchido.
- **RN-21**: O valor do pagamento deve ser igual ao total da comanda no momento do registro. Se o total mudar enquanto o pagamento estiver `PENDENTE` (novo item ou pedido cancelado), o pagamento deve ser cancelado e refeito.

### 4.4 Auditoria

- **RN-14**: `AuditoriaLog` é imutável (sem setters, sem alteração, sem remoção) e registra quem, quando, entidade/ID, ação e resumo. É obrigatório para: abertura, fechamento e cancelamento de comanda, alteração de preço, registro e confirmação de pagamento, e inativação de mesa/produto/garçom.

---

## 5. Permissões, relatórios e consultas

### 5.1 Matriz de permissões

| Ação | `GARCOM` | `CAIXA` | `GERENTE` | `ADMIN` |
|---|---|---|---|---|
| Abrir comanda e lançar pedidos/itens | sim | não | sim | sim |
| Registrar/confirmar pagamento e fechar comanda | não | sim | sim | sim |
| Cancelar comanda | não | não | sim | sim |
| Alterar preço de produto | não | não | sim | sim |
| Cadastros e inativação | não | não | sim | sim |
| Relatórios e log de auditoria | não | não | sim | sim |

Violações lançam `AcessoNegadoException`. A verificação fica na camada de serviço (`SessaoService`), nunca apenas na UI.

### 5.2 Relatórios (correção D-12)

- Faturamento, produtos mais vendidos e desempenho por garçom consideram **apenas comandas `FECHADA`** e **nunca** somam comandas `CANCELADA`. Comandas `ABERTA` não entram no faturamento.
- Agrupar sempre por identificador único: `matricula` do garçom, `id` do cliente, `id` do produto. Nunca só pelo nome.
- Itens de pedidos `CANCELADO` não entram nas somas.
- O período é filtrado por `encerradaEm` da comanda.

---

## 6. Plano de arquitetura e roteiro de construção inicial

### 6.1 Estrutura de pacotes

1. `com.comandas.domain.enums`: os seis enums da seção 2.
2. `com.comandas.domain.exception`: `RegraNegocioException` (base), `EstadoInvalidoException`, `MesaOcupadaException`, `AcessoNegadoException`, `EntidadeNaoEncontradaException`.
3. `com.comandas.domain.model`: entidades da seção 3. As entidades validam regras em seus métodos (`comanda.adicionarPedido(...)`, `comanda.fechar(...)`, `comanda.cancelar(...)`, `itemPedido.calcularSubtotal()`).
4. `com.comandas.repository`:
   - Interfaces: `MesaRepository`, `GarcomRepository`, `ClienteRepository`, `ProdutoRepository`, `ComandaRepository`, `AuditoriaRepository`.
   - `InMemory*Repository` thread-safe (`ConcurrentHashMap`, locks por mesa/comanda).
   - Opcional: `DatabaseConfig` e `JdbcComandaRepository`, lendo `DATABASE_URL`.
5. `com.comandas.service`: `SessaoService`, `ComandaService`, `CatalogoService`, `RelatorioService`.
6. `com.comandas.seed`: `DataSeeder` com massa realista (mesas livres, ocupadas e inativa; garçons em turnos; clientes com LGPD; cardápio; comandas abertas, fechadas e canceladas; logs iniciais).
7. `com.comandas.ui`: GUI com barra superior (usuário/perfil ativo e seletor rápido de perfil), cards de mesas (`LIVRE`/`OCUPADA`/`INATIVA`), painel de detalhes da comanda com lançamento rápido de itens, ação de pagamento e fechamento, cancelamento com motivo obrigatório, aba de cadastros/inativação e aba de relatórios + log de auditoria. A UI não contém regras de negócio e exibe as mensagens das exceções de domínio.
8. Testes em `src/test/java` (JUnit 5), espelhando os pacotes.

### 6.2 Testes obrigatórios

- Abertura duplicada na mesma mesa (inclusive concorrente, com várias threads).
- Abertura em mesa ou garçom inativo.
- Bloqueio de pedido/item em comanda `FECHADA` ou `CANCELADA`.
- Congelamento do preço unitário após reajuste do produto.
- Cancelamento exigindo `GERENTE`/`ADMIN` e motivo não vazio.
- Fechamento exigindo pagamento `PAGO` com valor igual ao total.
- Fechamento bloqueado com total zero.
- Pagamento com valor divergente e pagamento cancelado após mudança de total.
- Inativação de mesa com comanda `ABERTA` bloqueada.
- Validação de CPF, e-mail único e consentimento LGPD.
- Relatórios ignorando `CANCELADA` e agrupando por ID/matrícula (incluindo dois garçons com o mesmo nome).
- Imutabilidade e geração do `AuditoriaLog` nas ações críticas.

### 6.3 Entregas da construção inicial

1. Resumo da arquitetura OO e árvore de pastas, indicando como cada RN é protegida.
2. Código Java completo e compilável (classes, enums, exceções, repositórios, serviços, seed, GUI e testes), sem `TODO` em regras essenciais.
3. Guia de execução e roteiro de demonstração: compilar, rodar e demonstrar na tela, por exemplo (a) tentar abrir duas comandas na mesma mesa, (b) tentar cancelar como `GARCOM` e depois como `GERENTE`, (c) alterar o preço de um produto e conferir que a comanda antiga mantém o preço anterior.

---

## 7. Decisões tomadas e pontos em aberto

**Decisões já tomadas (alterar aqui se necessário):**

- Build: **Maven**, Java 21.
- GUI: **JavaFX** (sem dependências externas, coerente com "Java puro"), com visual próprio em cards, usando `Nimbus` ou estilização manual.
- Testes: JUnit 5.
- `Garcom` está sempre vinculado a um `Usuario` com perfil `GARCOM`.
- Pagamento único, sem parcial e sem troco; valor igual ao total.
- Comanda sem itens não pode ser fechada.
- Cliente é opcional na comanda.
- Faturamento considera apenas comandas `FECHADA`.

**Fora de escopo na v1.2:** autenticação com senha, reabertura de comanda, pagamento parcial/dividido, gorjeta e taxa de serviço, impressão de cupom, estoque.