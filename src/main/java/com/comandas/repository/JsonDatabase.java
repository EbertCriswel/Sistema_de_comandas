package com.comandas.repository;

import com.comandas.domain.enums.*;
import com.comandas.domain.model.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

public final class JsonDatabase {
    private final Path arquivo;
    private final ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    public JsonDatabase(Path arquivo) {
        this.arquivo = Objects.requireNonNull(arquivo).toAbsolutePath().normalize();
    }

    public Optional<List<Usuario>> carregar(InMemoryMesaRepository mesas, InMemoryGarcomRepository garçons,
                                            InMemoryClienteRepository clientes, InMemoryProdutoRepository produtos,
                                            InMemoryComandaRepository comandas, InMemoryAuditoriaRepository auditoria) {
        if (!Files.exists(arquivo)) return Optional.empty();
        try {
            Dados dados = mapper.readValue(arquivo.toFile(), Dados.class);
            return Optional.of(restaurar(dados, mesas, garçons, clientes, produtos, comandas, auditoria));
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Não foi possível carregar os dados JSON de " + arquivo, e);
        }
    }

    public void salvar(List<Usuario> usuarios, InMemoryMesaRepository mesas, InMemoryGarcomRepository garçons,
                       InMemoryClienteRepository clientes, InMemoryProdutoRepository produtos,
                       InMemoryComandaRepository comandas, InMemoryAuditoriaRepository auditoria) {
        Dados dados = capturar(usuarios, mesas, garçons, clientes, produtos, comandas, auditoria);
        Path temporario = arquivo.resolveSibling(arquivo.getFileName() + ".tmp");
        try {
            Files.createDirectories(arquivo.getParent());
            mapper.writeValue(temporario.toFile(), dados);
            try {
                Files.move(temporario, arquivo, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporario, arquivo, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível salvar os dados JSON em " + arquivo, e);
        }
    }

    private List<Usuario> restaurar(Dados dados, InMemoryMesaRepository mesas, InMemoryGarcomRepository garçons,
                                    InMemoryClienteRepository clientes, InMemoryProdutoRepository produtos,
                                    InMemoryComandaRepository comandas, InMemoryAuditoriaRepository auditoria) {
        Map<UUID, Usuario> usuariosPorId = new HashMap<>();
        for (UsuarioDados item : dados.usuarios()) {
            Usuario usuario = new Usuario(UUID.fromString(item.id()), item.nome(), item.login(),
                    PerfilUsuario.valueOf(item.perfil()), item.ativo(), item.credencial());
            usuariosPorId.put(usuario.getId(), usuario);
        }

        Map<Integer, Mesa> mesasPorNumero = new HashMap<>();
        for (MesaDados item : dados.mesas()) {
            Mesa mesa = new Mesa(item.numero(), item.localizacao(), item.capacidade(), item.ativo());
            mesas.salvar(mesa);
            mesasPorNumero.put(mesa.getNumero(), mesa);
        }
        for (GarcomDados item : dados.garcons()) {
            garçons.salvar(new Garcom(item.matricula(), item.nome(), item.telefone(), Turno.valueOf(item.turno()),
                    exigir(usuariosPorId, UUID.fromString(item.usuarioId()), "Usuário"), item.ativo()));
        }

        Map<UUID, Cliente> clientesPorId = new HashMap<>();
        for (ClienteDados item : dados.clientes()) {
            Cliente cliente = new Cliente(UUID.fromString(item.id()), item.nome(), item.cpf(), item.telefone(),
                    item.email(), item.consentimentoLgpd(), Instant.parse(item.dataConsentimento()),
                    item.pontosFidelidade());
            clientes.salvar(cliente);
            clientesPorId.put(cliente.getId(), cliente);
        }

        Map<UUID, Produto> produtosPorId = new HashMap<>();
        for (ProdutoDados item : dados.produtos()) {
            Produto produto = new Produto(UUID.fromString(item.id()), item.nome(),
                    item.descricao() == null ? "" : item.descricao(),
                    item.categoria() == null ? CategoriaProduto.OUTRO : CategoriaProduto.valueOf(item.categoria()),
                    new BigDecimal(item.preco()), item.ativo());
            produtos.salvar(produto);
            produtosPorId.put(produto.getId(), produto);
        }

        for (ComandaDados item : dados.comandas()) {
            List<Pedido> pedidosDaComanda = item.pedidos().stream().map(pedido -> {
                List<ItemPedido> itens = pedido.itens().stream().map(i ->
                        new ItemPedido(UUID.fromString(i.id()),
                                exigir(produtosPorId, UUID.fromString(i.produtoId()), "Produto"),
                                i.quantidade(), new BigDecimal(i.valorUnitario()))).toList();
                return Pedido.restaurar(UUID.fromString(pedido.id()), Instant.parse(pedido.criadoEm()), itens,
                        StatusPedido.valueOf(pedido.status()));
            }).toList();
            Pagamento pagamento = item.pagamento() == null ? null : Pagamento.restaurar(
                    UUID.fromString(item.pagamento().id()), FormaPagamento.valueOf(item.pagamento().forma()),
                    new BigDecimal(item.pagamento().valor()), SituacaoPagamento.valueOf(item.pagamento().situacao()),
                    item.pagamento().registradoPorId() == null ? null
                            : exigir(usuariosPorId, UUID.fromString(item.pagamento().registradoPorId()), "Usuário"),
                    Instant.parse(item.pagamento().registradoEm()));
            Comanda comanda = Comanda.restaurar(UUID.fromString(item.id()),
                    exigir(mesasPorNumero, item.mesaNumero(), "Mesa"),
                    garçons.buscar(item.garcomMatricula()).orElseThrow(() -> new IllegalStateException("Garçom não encontrado.")),
                    item.clienteId() == null ? null : exigir(clientesPorId, UUID.fromString(item.clienteId()), "Cliente"),
                    Instant.parse(item.abertaEm()), pedidosDaComanda, StatusComanda.valueOf(item.status()),
                    pagamento, item.encerradaEm() == null ? null : Instant.parse(item.encerradaEm()),
                    item.motivoCancelamento());
            comandas.salvar(comanda);
        }
        for (AuditoriaDados item : dados.auditoria()) {
            auditoria.salvar(AuditoriaLog.restaurar(UUID.fromString(item.id()), Instant.parse(item.quando()),
                    exigir(usuariosPorId, UUID.fromString(item.usuarioId()), "Usuário"), item.entidade(),
                    UUID.fromString(item.entidadeId()), item.acao(), item.resumo()));
        }
        return List.copyOf(usuariosPorId.values());
    }

    private Dados capturar(List<Usuario> usuarios, InMemoryMesaRepository mesas, InMemoryGarcomRepository garçons,
                           InMemoryClienteRepository clientes, InMemoryProdutoRepository produtos,
                           InMemoryComandaRepository comandas, InMemoryAuditoriaRepository auditoria) {
        List<UsuarioDados> usuariosDados = usuarios.stream().map(u -> new UsuarioDados(
                u.getId().toString(), u.getNome(), u.getLogin(), u.getPerfil().name(), u.isAtivo(),
                u.getCredencialPersistida())).toList();
        List<MesaDados> mesasDados = mesas.listar().stream().map(m ->
                new MesaDados(m.getNumero(), m.getLocalizacao(), m.getCapacidade(), m.isAtivo())).toList();
        List<GarcomDados> garconsDados = garçons.listar().stream().map(g -> new GarcomDados(
                g.getMatricula(), g.getNome(), g.getTelefone(), g.getTurno().name(),
                g.getUsuario().getId().toString(), g.isAtivo())).toList();
        List<ClienteDados> clientesDados = clientes.listar().stream().map(c -> new ClienteDados(
                c.getId().toString(), c.getNome(), c.getCpf(), c.getTelefone(), c.getEmail(),
                c.isConsentimentoLgpd(), c.getDataConsentimento().toString(), c.getPontosFidelidade())).toList();
        List<ProdutoDados> produtosDados = produtos.listar().stream().map(p -> new ProdutoDados(
                p.getId().toString(), p.getNome(), p.getDescricao(), p.getCategoria().name(),
                p.getPreco().toPlainString(), p.isAtivo())).toList();
        List<ComandaDados> comandasDados = comandas.listar().stream().map(c -> new ComandaDados(
                c.getId().toString(), c.getMesa().getNumero(), c.getGarcom().getMatricula(),
                c.getCliente() == null ? null : c.getCliente().getId().toString(), c.getStatus().name(),
                c.getPedidos().stream().map(p -> new PedidoDados(p.getId().toString(), p.getStatus().name(),
                        p.getCriadoEm().toString(), p.getItens().stream().map(i -> new ItemDados(
                                i.getId().toString(), i.getProduto().getId().toString(), i.getQuantidade(),
                                i.getValorUnitario().toPlainString())).toList())).toList(),
                c.getPagamento().map(p -> new PagamentoDados(p.getId().toString(), p.getForma().name(),
                        p.getValor().toPlainString(), p.getSituacao().name(),
                        p.getRegistradoPor() == null ? null : p.getRegistradoPor().getId().toString(),
                        p.getRegistradoEm().toString())).orElse(null),
                c.getAbertaEm().toString(), c.getEncerradaEm() == null ? null : c.getEncerradaEm().toString(),
                c.getMotivoCancelamento())).toList();
        List<AuditoriaDados> auditoriaDados = auditoria.listar().stream().map(a -> new AuditoriaDados(
                a.getId().toString(), a.getQuando().toString(), a.getUsuario().getId().toString(),
                a.getEntidade(), a.getEntidadeId().toString(), a.getAcao(), a.getResumo())).toList();
        return new Dados(usuariosDados, mesasDados, garconsDados, clientesDados, produtosDados, comandasDados, auditoriaDados);
    }

    private static <K, V> V exigir(Map<K, V> dados, K chave, String entidade) {
        V valor = dados.get(chave);
        if (valor == null) throw new IllegalStateException(entidade + " referenciado não encontrado: " + chave);
        return valor;
    }

    private record Dados(List<UsuarioDados> usuarios, List<MesaDados> mesas, List<GarcomDados> garcons,
                        List<ClienteDados> clientes, List<ProdutoDados> produtos, List<ComandaDados> comandas,
                        List<AuditoriaDados> auditoria) {
    }

    private record UsuarioDados(String id, String nome, String login, String perfil, boolean ativo, String credencial) {
    }

    private record MesaDados(int numero, String localizacao, int capacidade, boolean ativo) {
    }

    private record GarcomDados(String matricula, String nome, String telefone, String turno, String usuarioId, boolean ativo) {
    }

    private record ClienteDados(String id, String nome, String cpf, String telefone, String email,
                                boolean consentimentoLgpd, String dataConsentimento, int pontosFidelidade) {
    }

    private record ProdutoDados(String id, String nome, String descricao, String categoria, String preco, boolean ativo) {
    }

    private record ComandaDados(String id, int mesaNumero, String garcomMatricula, String clienteId, String status,
                                List<PedidoDados> pedidos, PagamentoDados pagamento, String abertaEm,
                                String encerradaEm, String motivoCancelamento) {
    }

    private record PedidoDados(String id, String status, String criadoEm, List<ItemDados> itens) {
    }

    private record ItemDados(String id, String produtoId, int quantidade, String valorUnitario) {
    }

    private record PagamentoDados(String id, String forma, String valor, String situacao, String registradoPorId,
                                  String registradoEm) {
    }

    private record AuditoriaDados(String id, String quando, String usuarioId, String entidade, String entidadeId,
                                  String acao, String resumo) {
    }
}
