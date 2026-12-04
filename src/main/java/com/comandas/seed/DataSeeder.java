package com.comandas.seed;

import com.comandas.domain.enums.*;
import com.comandas.domain.model.*;
import com.comandas.repository.*;
import com.comandas.service.*;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public final class DataSeeder {
    private DataSeeder() {
    }

    public record Aplicacao(InMemoryMesaRepository mesas, InMemoryGarcomRepository garçons,
                            InMemoryClienteRepository clientes, InMemoryProdutoRepository produtos,
                            InMemoryComandaRepository comandas, InMemoryAuditoriaRepository auditoria,
                            List<Usuario> usuarios, SessaoService sessao, ComandaService comandaService,
                            CatalogoService catalogoService, RelatorioService relatorioService,
                            JsonDatabase bancoJson) {
        public void persistir() {
            if (bancoJson != null) {
                bancoJson.salvar(sessao.usuarios(), mesas, garçons, clientes, produtos, comandas, auditoria);
            }
        }
    }

    public static Aplicacao criar() {
        return criar(null);
    }

    public static Aplicacao criarPersistente() {
        return criar(Path.of("data", "comandas.json"));
    }

    public static Aplicacao criar(Path arquivoJson) {
        InMemoryMesaRepository mesas = new InMemoryMesaRepository();
        InMemoryGarcomRepository garçons = new InMemoryGarcomRepository();
        InMemoryClienteRepository clientes = new InMemoryClienteRepository();
        InMemoryProdutoRepository produtos = new InMemoryProdutoRepository();
        InMemoryComandaRepository comandas = new InMemoryComandaRepository();
        InMemoryAuditoriaRepository auditoria = new InMemoryAuditoriaRepository();
        JsonDatabase bancoJson = arquivoJson == null ? null : new JsonDatabase(arquivoJson);

        Optional<List<Usuario>> carregados = bancoJson == null ? Optional.empty()
                : bancoJson.carregar(mesas, garçons, clientes, produtos, comandas, auditoria);
        List<Usuario> usuarios = carregados.orElseGet(() ->
                popularDadosDemo(mesas, garçons, clientes, produtos, comandas, auditoria));

        Usuario inicial = usuarios.stream().filter(u -> u.getPerfil() == PerfilUsuario.GERENTE && u.isAtivo())
                .findFirst().orElseGet(() -> usuarios.stream().filter(Usuario::isAtivo).findFirst()
                        .orElseThrow(() -> new IllegalStateException("Não há usuário ativo para iniciar a sessão.")));
        SessaoService sessao = new SessaoService(usuarios, inicial);
        ComandaService cs = new ComandaService(mesas, garçons, produtos, comandas, auditoria, sessao);
        CatalogoService cat = new CatalogoService(mesas, garçons, produtos, clientes, comandas, auditoria, sessao);
        RelatorioService rel = new RelatorioService(comandas, auditoria, sessao);
        Aplicacao app = new Aplicacao(mesas, garçons, clientes, produtos, comandas, auditoria, usuarios,
                sessao, cs, cat, rel, bancoJson);
        if (bancoJson != null && carregados.isEmpty()) app.persistir();
        return app;
    }

    private static List<Usuario> popularDadosDemo(InMemoryMesaRepository mesas,
                                                   InMemoryGarcomRepository garçons,
                                                   InMemoryClienteRepository clientes,
                                                   InMemoryProdutoRepository produtos,
                                                   InMemoryComandaRepository comandas,
                                                   InMemoryAuditoriaRepository auditoria) {
        Usuario uGarcom = new Usuario("Ana Ribeiro", "ana", PerfilUsuario.GARCOM);
        Usuario uGarcom2 = new Usuario("Bruno Costa", "bruno", PerfilUsuario.GARCOM);
        Usuario caixa = new Usuario("Camila Souza", "caixa", PerfilUsuario.CAIXA);
        Usuario gerente = new Usuario("Daniel Lima", "gerente", PerfilUsuario.GERENTE);
        Usuario admin = new Usuario("Equipe Administrativa", "admin", PerfilUsuario.ADMIN);
        List<Usuario> usuarios = List.of(uGarcom, uGarcom2, caixa, gerente, admin);
        Garcom g1 = new Garcom("G001", "Ana Ribeiro", "(11) 99999-1001", Turno.MANHA, uGarcom);
        Garcom g2 = new Garcom("G002", "Bruno Costa", "(11) 99999-1002", Turno.NOITE, uGarcom2);
        garçons.salvar(g1);
        garçons.salvar(g2);
        for (int i = 1; i <= 8; i++) mesas.salvar(new Mesa(i, i <= 4 ? "Salão principal" : "Varanda", i <= 4 ? 4 : 2));
        mesas.buscar(8).orElseThrow().inativar(false);
        Cliente cliente = new Cliente("Mariana Oliveira", "52998224725", "(11) 98888-1001", "mariana@example.com", true);
        clientes.salvar(cliente);
        Produto cafe = new Produto("Café coado", "Café filtrado na hora.", CategoriaProduto.BEBIDA, new BigDecimal("6.50"));
        Produto suco = new Produto("Suco natural", "Suco natural da fruta.", CategoriaProduto.BEBIDA, new BigDecimal("11.00"));
        Produto sanduiche = new Produto("Sanduíche da casa", "Sanduíche artesanal preparado na hora.", CategoriaProduto.PRATO, new BigDecimal("24.90"));
        Produto agua = new Produto("Água mineral", "Garrafa 500 ml.", CategoriaProduto.BEBIDA, new BigDecimal("5.00"));
        for (Produto p : List.of(cafe, suco, sanduiche, agua)) produtos.salvar(p);

        Comanda aberta = new Comanda(mesas.buscar(1).orElseThrow(), g1, cliente);
        Pedido pa = aberta.adicionarPedido();
        aberta.adicionarItem(pa.getId(), cafe, 2);
        aberta.adicionarItem(pa.getId(), sanduiche, 1);
        comandas.salvar(aberta);
        Comanda fechada = new Comanda(mesas.buscar(5).orElseThrow(), g2, cliente);
        Pedido pf = fechada.adicionarPedido();
        fechada.adicionarItem(pf.getId(), suco, 2);
        Pagamento pagamento = new Pagamento(FormaPagamento.PIX, fechada.calcularTotal());
        pagamento.confirmar(caixa);
        fechada.registrarPagamento(pagamento);
        fechada.fechar();
        int pontosDemonstrativos = fechada.calcularTotal().setScale(0, java.math.RoundingMode.FLOOR).intValueExact();
        cliente.adicionarPontosFidelidade(pontosDemonstrativos);
        comandas.salvar(fechada);
        Comanda cancelada = new Comanda(mesas.buscar(6).orElseThrow(), g1, null);
        cancelada.cancelar("Registro demonstrativo cancelado");
        comandas.salvar(cancelada);
        auditoria.salvar(new AuditoriaLog(uGarcom, "Comanda", aberta.getId(), "ABERTURA", "Comanda demonstrativa aberta na mesa 1."));
        auditoria.salvar(new AuditoriaLog(caixa, "Comanda", fechada.getId(), "REGISTRO_PAGAMENTO", "Pagamento PIX registrado."));
        auditoria.salvar(new AuditoriaLog(caixa, "Comanda", fechada.getId(), "CONFIRMACAO_PAGAMENTO", "Pagamento PIX confirmado."));
        auditoria.salvar(new AuditoriaLog(gerente, "Comanda", fechada.getId(), "FECHAMENTO", "Comanda histórica fechada para demonstração."));
        auditoria.salvar(new AuditoriaLog(gerente, "Cliente", cliente.getId(), "PONTOS_FIDELIDADE",
                pontosDemonstrativos + " pontos demonstrativos acumulados pela comanda fechada."));
        auditoria.salvar(new AuditoriaLog(gerente, "Comanda", cancelada.getId(), "CANCELAMENTO", "Comanda demonstrativa cancelada."));
        return usuarios;
    }
}
