package com.comandas.service;

import com.comandas.domain.enums.*;
import com.comandas.domain.exception.*;
import com.comandas.domain.model.*;
import com.comandas.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class ComandaServiceTest {
    private InMemoryMesaRepository mesas;
    private InMemoryGarcomRepository garçons;
    private InMemoryClienteRepository clientes;
    private InMemoryProdutoRepository produtos;
    private InMemoryComandaRepository comandas;
    private InMemoryAuditoriaRepository auditoria;
    private Usuario userGarcom, userGarcom2, caixa, gerente;
    private Garcom g1, g2;
    private Produto cafe;
    private SessaoService sessao;
    private ComandaService service;
    private CatalogoService catalogo;

    @BeforeEach
    void setup() {
        mesas = new InMemoryMesaRepository();
        garçons = new InMemoryGarcomRepository();
        clientes = new InMemoryClienteRepository();
        produtos = new InMemoryProdutoRepository();
        comandas = new InMemoryComandaRepository();
        auditoria = new InMemoryAuditoriaRepository();
        userGarcom = new Usuario("Alex Silva", "alex", PerfilUsuario.GARCOM);
        userGarcom2 = new Usuario("Alex Silva", "alex2", PerfilUsuario.GARCOM);
        caixa = new Usuario("Caixa", "cx", PerfilUsuario.CAIXA);
        gerente = new Usuario("Gerente", "gr", PerfilUsuario.GERENTE);
        g1 = new Garcom("G-01", "Alex Silva", Turno.MANHA, userGarcom);
        g2 = new Garcom("G-02", "Alex Silva", Turno.NOITE, userGarcom2);
        garçons.salvar(g1);
        garçons.salvar(g2);
        mesas.salvar(new Mesa(1, "Salão", 4));
        mesas.salvar(new Mesa(2, "Varanda", 2));
        mesas.salvar(new Mesa(3, "Fundo", 2));
        cafe = new Produto("Café", new BigDecimal("6.50"));
        produtos.salvar(cafe);
        sessao = new SessaoService(List.of(userGarcom, userGarcom2, caixa, gerente), userGarcom);
        service = new ComandaService(mesas, garçons, produtos, comandas, auditoria, sessao);
        catalogo = new CatalogoService(mesas, garçons, produtos, clientes, comandas, auditoria, sessao);
    }

    @Test
    void naoAbreDuasComandasNaMesmaMesa() {
        service.abrir(1, "G-01");
        assertThrows(MesaOcupadaException.class, () -> service.abrir(1, "G-02"));
    }

    @Test
    void repositoriosEContextoImpedemDuplicidadeDeIdentificadores() {
        assertThrows(IllegalArgumentException.class, () -> mesas.salvar(new Mesa(1, "Outro local", 4)));
        assertThrows(IllegalArgumentException.class, () -> garçons.salvar(new Garcom("G-01", "Duplicado", Turno.TARDE, new Usuario("Novo", "novo", PerfilUsuario.GARCOM))));
        assertThrows(IllegalArgumentException.class, () -> new SessaoService(List.of(userGarcom, new Usuario("Repetido", "ALEX", PerfilUsuario.ADMIN)), userGarcom));
    }

    @Test
    void aberturaConcorrenteEmMesaResultaEmApenasUmaComanda() throws Exception {
        int n = 24;
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < n; i++)
            results.add(pool.submit(() -> {
                start.await();
                try {
                    service.abrir(1, "G-01");
                    return true;
                } catch (MesaOcupadaException e) {
                    return false;
                }
            }));
        start.countDown();
        int aberturas = 0;
        for (Future<Boolean> r : results) if (r.get(5, TimeUnit.SECONDS)) aberturas++;
        pool.shutdownNow();
        assertEquals(1, aberturas);
        assertEquals(1, service.listar().stream().filter(c -> c.getStatus() == StatusComanda.ABERTA).count());
    }

    @Test
    void naoAbreComMesaOuGarcomInativo() {
        mesas.buscar(1).orElseThrow().inativar(false);
        assertThrows(RegraNegocioException.class, () -> service.abrir(1, "G-01"));
        garçons.buscar("G-01").orElseThrow().inativar();
        assertThrows(RegraNegocioException.class, () -> service.abrir(2, "G-01"));
    }

    @Test
    void pedidoItemBloqueadosDepoisDeFechadaOuCancelada() {
        Comanda c = criarComandaComItem(1);
        UUID pedidoFechado = c.getPedidos().get(0).getId();
        pagarEFechar(c);
        assertThrows(EstadoInvalidoException.class, () -> service.adicionarPedido(c.getId()));
        assertThrows(EstadoInvalidoException.class,
                () -> service.adicionarItem(c.getId(), pedidoFechado, cafe.getId(), 1));
        Comanda cancelada = service.abrir(2, "G-01");
        Pedido pedidoCancelado = service.adicionarPedido(cancelada.getId());
        sessao.definirUsuario(gerente);
        service.cancelar(cancelada.getId(), "Desistência");
        assertThrows(EstadoInvalidoException.class, () -> cancelada.adicionarPedido());
        assertThrows(EstadoInvalidoException.class,
                () -> service.adicionarItem(cancelada.getId(), pedidoCancelado.getId(), cafe.getId(), 1));
    }

    @Test
    void precoDoItemFicaCongeladoQuandoProdutoMuda() {
        Comanda c = criarComandaComItem(1);
        ItemPedido item = c.getPedidos().get(0).getItens().get(0);
        sessao.definirUsuario(gerente);
        catalogo.alterarPreco(cafe.getId(), new BigDecimal("9.99"));
        assertEquals(new BigDecimal("6.50"), item.getValorUnitario());
        assertEquals(new BigDecimal("6.50"), c.calcularTotal());
    }

    @Test
    void cancelamentoExigePerfilGerenteEJustificativa() {
        Comanda c = service.abrir(1, "G-01");
        assertThrows(AcessoNegadoException.class, () -> service.cancelar(c.getId(), "motivo"));
        sessao.definirUsuario(gerente);
        assertThrows(IllegalArgumentException.class, () -> service.cancelar(c.getId(), "  "));
        service.cancelar(c.getId(), "Solicitação do cliente");
        assertEquals(StatusComanda.CANCELADA, c.getStatus());
    }

    @Test
    void fechamentoExigePagamentoPagoIgualAoTotal() {
        Comanda c = criarComandaComItem(1);
        sessao.definirUsuario(caixa);
        assertThrows(EstadoInvalidoException.class, () -> service.fechar(c.getId()));
        assertThrows(IllegalArgumentException.class, () -> service.registrarPagamento(c.getId(), FormaPagamento.PIX, new BigDecimal("6.49")));
        service.registrarPagamento(c.getId(), FormaPagamento.PIX, new BigDecimal("6.50"));
        service.confirmarPagamento(c.getId());
        service.fechar(c.getId());
        assertEquals(StatusComanda.FECHADA, c.getStatus());
    }

    @Test
    void bloqueiaFechamentoComTotalZero() {
        Comanda c = service.abrir(1, "G-01");
        sessao.definirUsuario(caixa);
        assertThrows(EstadoInvalidoException.class, () -> service.fechar(c.getId()));
    }

    @Test
    void pagamentoPendenteCancelaQuandoTotalMuda() {
        Comanda c = criarComandaComItem(1);
        sessao.definirUsuario(caixa);
        Pagamento pagamento = service.registrarPagamento(c.getId(), FormaPagamento.DINHEIRO, new BigDecimal("6.50"));
        sessao.definirUsuario(userGarcom);
        Pedido pedido = service.adicionarPedido(c.getId());
        service.adicionarItem(c.getId(), pedido.getId(), cafe.getId(), 1);
        assertEquals(SituacaoPagamento.CANCELADO, pagamento.getSituacao());
        sessao.definirUsuario(caixa);
        assertThrows(EstadoInvalidoException.class, () -> service.confirmarPagamento(c.getId()));
    }

    @Test
    void inativacaoMesaOcupadaBloqueada() {
        service.abrir(1, "G-01");
        sessao.definirUsuario(gerente);
        assertThrows(RegraNegocioException.class, () -> catalogo.inativarMesa(1));
    }

    @Test
    void alteracaoERemocoesDeItemBloqueadasQuandoComandaFechada() {
        Comanda c = criarComandaComItem(1);
        ItemPedido item = c.getPedidos().get(0).getItens().get(0);
        UUID pedidoId = c.getPedidos().get(0).getId();
        pagarEFechar(c);
        assertThrows(EstadoInvalidoException.class, () -> service.alterarQuantidadeItem(c.getId(), pedidoId, item.getId(), 2));
        assertThrows(EstadoInvalidoException.class, () -> service.removerItem(c.getId(), pedidoId, item.getId()));
    }

    @Test
    void validaCpfEmailUnicoConsentimentoEData() {
        Cliente c = new Cliente("Mariana", "52998224725", "maria@example.com", true);
        clientes.salvar(c);
        assertNotNull(c.getDataConsentimento());
        assertTrue(c.getDataConsentimento().isBefore(Instant.now().plusSeconds(1)));
        assertThrows(IllegalArgumentException.class, () -> new Cliente("Errado", "12345678901", "x@example.com", true));
        assertThrows(IllegalArgumentException.class, () -> new Cliente("Errado", "52998224725", "invalido", true));
        assertThrows(IllegalArgumentException.class, () -> new Cliente("Errado", "52998224725", "x@example.com", false));
        Cliente mesmoEmail = new Cliente("Outro", "11144477735", "maria@example.com", true);
        assertThrows(IllegalArgumentException.class, () -> clientes.salvar(mesmoEmail));
        Cliente mesmoCpf = new Cliente("Outra", "52998224725", "outra@example.com", true);
        assertThrows(IllegalArgumentException.class, () -> clientes.salvar(mesmoCpf));
    }

    @Test
    void senhaDeUsuarioAutenticaEPermaneceProtegida() {
        sessao.definirUsuario(gerente);
        char[] senha = "senha-segura-123".toCharArray();
        Usuario novo = catalogo.cadastrarUsuario("Novo Garçom", "novo.garcom", PerfilUsuario.GARCOM, senha);
        assertTrue(novo.possuiSenhaConfigurada());
        assertFalse(novo.getCredencialPersistida().contains("senha-segura-123"));
        assertThrows(AcessoNegadoException.class,
                () -> sessao.autenticar("novo.garcom", "incorreta-123".toCharArray()));
        assertSame(novo, sessao.autenticar("NOVO.GARCOM", "senha-segura-123".toCharArray()));
        sessao.definirUsuario(gerente);
        assertThrows(IllegalArgumentException.class, () -> catalogo.cadastrarGarcom(
                "G-03", "Novo Garçom", "", Turno.TARDE, novo));
        Garcom garcom = catalogo.cadastrarGarcom("G-03", "Novo Garçom", "(11) 99999-1234", Turno.TARDE, novo);
        assertEquals("11999991234", garcom.getTelefone());
    }

    @Test
    void cadastroUnicoDeFuncionarioCriaAcessoEScadastroDeGarcomVinculados() {
        sessao.definirUsuario(gerente);
        int usuariosAntes = sessao.usuarios().size();
        Usuario novo = catalogo.cadastrarFuncionario("João Santos", "joao.santos", PerfilUsuario.GARCOM,
                "senha-inicial-123".toCharArray(), "G-10", "(11) 99999-1010", Turno.TARDE);

        assertEquals(usuariosAntes + 1, sessao.usuarios().size());
        Garcom garcom = catalogo.garçons().stream()
                .filter(g -> g.getMatricula().equals("G-10")).findFirst().orElseThrow();
        assertSame(novo, garcom.getUsuario());
        assertEquals("João Santos", garcom.getNome());
        assertSame(novo, sessao.autenticar("joao.santos", "senha-inicial-123".toCharArray()));
    }

    @Test
    void cadastroInvalidoDeGarcomNaoDeixaAcessoOrfaoEInativacaoBloqueiaLogin() {
        sessao.definirUsuario(gerente);
        int usuariosAntes = sessao.usuarios().size();
        assertThrows(IllegalArgumentException.class, () -> catalogo.cadastrarFuncionario(
                "Novo Garçom", "novo.garcom", PerfilUsuario.GARCOM,
                "senha-inicial-123".toCharArray(), "G-11", "", Turno.TARDE));
        assertEquals(usuariosAntes, sessao.usuarios().size());
        assertTrue(catalogo.garçons().stream().noneMatch(g -> g.getMatricula().equals("G-11")));

        Usuario novo = catalogo.cadastrarFuncionario("Novo Garçom", "novo.garcom", PerfilUsuario.GARCOM,
                "senha-inicial-123".toCharArray(), "G-11", "(11) 99999-1011", Turno.TARDE);
        catalogo.inativarUsuario(novo.getId());
        assertFalse(novo.isAtivo());
        assertFalse(catalogo.garçons().stream().filter(g -> g.getMatricula().equals("G-11"))
                .findFirst().orElseThrow().isAtivo());
        assertThrows(AcessoNegadoException.class,
                () -> sessao.autenticar("novo.garcom", "senha-inicial-123".toCharArray()));
    }

    @Test
    void acumulaPontosSomenteAoFecharComandaVinculadaAoCliente() {
        Cliente cliente = new Cliente("Mariana", "52998224725", "(11) 98888-1000", "maria@example.com", true);
        clientes.salvar(cliente);
        Comanda comanda = service.abrir(1, "G-01", cliente);
        Pedido pedido = service.adicionarPedido(comanda.getId());
        service.adicionarItem(comanda.getId(), pedido.getId(), cafe.getId(), 1);
        assertEquals(0, cliente.getPontosFidelidade());

        pagarEFechar(comanda);

        assertEquals(6, cliente.getPontosFidelidade());
        assertTrue(auditoria.listar().stream().anyMatch(log ->
                log.getEntidadeId().equals(comanda.getId()) && log.getAcao().equals("PONTOS_FIDELIDADE")));
    }

    @Test
    void novosCadastrosExigemTelefoneValido() {
        assertThrows(IllegalArgumentException.class,
                () -> new Cliente("Mariana", "52998224725", "", "maria@example.com", true));
        assertThrows(IllegalArgumentException.class,
                () -> new Garcom("G-03", "Novo", "", Turno.TARDE, userGarcom));
    }

    @Test
    void relatorioIgnoraCanceladasEAgrupaPorMatriculaMesmoComNomesIguais() {
        Comanda a = criarComandaComItem(1);
        pagarEFechar(a);
        Comanda b = service.abrir(2, "G-02");
        Pedido pb = service.adicionarPedido(b.getId());
        service.adicionarItem(b.getId(), pb.getId(), cafe.getId(), 2);
        pagarEFechar(b);
        Comanda c = criarComandaComItem(3);
        sessao.definirUsuario(gerente);
        service.cancelar(c.getId(), "Teste");
        sessao.definirUsuario(gerente);
        RelatorioService rel = new RelatorioService(comandas, auditoria, sessao);
        Instant inicio = Instant.now().minusSeconds(10), fim = Instant.now().plusSeconds(10);
        assertEquals(2, rel.desempenhoGarcom(inicio, fim).size());
        assertEquals(new BigDecimal("19.50"), rel.faturamento(inicio, fim));
        assertEquals(3, rel.produtosMaisVendidos(inicio, fim).get(cafe.getId()));
    }

    @Test
    void auditoriaCriticaGeradaEModeloSemSetters() {
        Comanda c = service.abrir(1, "G-01");
        assertTrue(auditoria.listar().stream().anyMatch(l -> l.getEntidadeId().equals(c.getId()) && l.getAcao().equals("ABERTURA")));
        assertTrue(Arrays.stream(AuditoriaLog.class.getMethods()).noneMatch(m -> m.getName().startsWith("set")));
        assertThrows(UnsupportedOperationException.class, () -> c.getPedidos().clear());
        assertThrows(UnsupportedOperationException.class, () -> auditoria.listar().clear());
    }

    @Test
    void cancelarComandaCancelaPagamentoPendente() {
        Comanda c = criarComandaComItem(1);
        sessao.definirUsuario(caixa);
        Pagamento pagamento = service.registrarPagamento(c.getId(), FormaPagamento.PIX, c.calcularTotal());
        sessao.definirUsuario(gerente);
        service.cancelar(c.getId(), "Cliente desistiu");
        assertEquals(SituacaoPagamento.CANCELADO, pagamento.getSituacao());
    }

    @Test
    void acoesCriticasGeramAuditoria() {
        Comanda c = criarComandaComItem(1);
        pagarEFechar(c);
        sessao.definirUsuario(gerente);
        catalogo.alterarPreco(cafe.getId(), new BigDecimal("7.00"));
        catalogo.inativarProduto(cafe.getId());
        catalogo.inativarMesa(3);
        catalogo.inativarGarcom("G-02");
        Set<String> acoes = new HashSet<>();
        auditoria.listar().forEach(l -> acoes.add(l.getAcao()));
        assertTrue(acoes.containsAll(Set.of("ABERTURA", "REGISTRO_PAGAMENTO", "CONFIRMACAO_PAGAMENTO", "FECHAMENTO", "ALTERACAO_PRECO", "INATIVACAO")));
    }

    @Test
    void seedFuncionaComPersistenciaEmMemoriaSemConfiguracaoExterna() {
        var app = com.comandas.seed.DataSeeder.criar();
        assertEquals(8, app.catalogoService().mesas().size());
        assertFalse(app.catalogoService().mesas().stream().filter(m -> m.getNumero() == 8).findFirst().orElseThrow().isAtivo());
        assertTrue(app.comandaService().listar().stream().anyMatch(c -> c.getStatus() == StatusComanda.ABERTA));
        assertTrue(app.comandaService().listar().stream().anyMatch(c -> c.getStatus() == StatusComanda.FECHADA));
        assertTrue(app.comandaService().listar().stream().anyMatch(c -> c.getStatus() == StatusComanda.CANCELADA));
    }

    private Comanda criarComandaComItem(int mesa) {
        Comanda c = service.abrir(mesa, "G-01");
        Pedido p = service.adicionarPedido(c.getId());
        service.adicionarItem(c.getId(), p.getId(), cafe.getId(), 1);
        return c;
    }

    private void pagarEFechar(Comanda c) {
        sessao.definirUsuario(caixa);
        service.registrarPagamento(c.getId(), FormaPagamento.PIX, c.calcularTotal());
        service.confirmarPagamento(c.getId());
        service.fechar(c.getId());
        sessao.definirUsuario(userGarcom);
    }
}
