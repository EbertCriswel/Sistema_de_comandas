package com.comandas.service;

import com.comandas.domain.enums.*;
import com.comandas.domain.exception.*;
import com.comandas.domain.model.*;
import com.comandas.repository.*;

import java.math.BigDecimal;
import java.util.*;

public class CatalogoService {
    private final MesaRepository mesas;
    private final GarcomRepository garçons;
    private final ProdutoRepository produtos;
    private final ClienteRepository clientes;
    private final ComandaRepository comandas;
    private final AuditoriaRepository logs;
    private final SessaoService sessao;

    public CatalogoService(MesaRepository m, GarcomRepository g, ProdutoRepository p, ClienteRepository c, ComandaRepository cs, AuditoriaRepository l, SessaoService s) {
        mesas = m;
        garçons = g;
        produtos = p;
        clientes = c;
        comandas = cs;
        logs = l;
        sessao = s;
    }

    private void gerente() {
        sessao.exigir(PerfilUsuario.GERENTE, PerfilUsuario.ADMIN);
    }

    public void cadastrarMesa(Mesa mesa) {
        gerente();
        if (mesas.buscar(mesa.getNumero()).isPresent()) throw new RegraNegocioException("Número de mesa duplicado.");
        mesas.salvar(mesa);
    }

    public Produto cadastrarProduto(String nome, BigDecimal preco) {
        gerente();
        Produto p = new Produto(nome, preco);
        produtos.salvar(p);
        return p;
    }

    public Cliente cadastrarCliente(Cliente c) {
        gerente();
        clientes.salvar(c);
        return c;
    }

    public Garcom cadastrarGarcom(String matricula, String nome, Turno turno, Usuario usuario) {
        gerente();
        Garcom g = new Garcom(matricula, nome, turno, usuario);
        garçons.salvar(g);
        return g;
    }

    public void alterarPreco(UUID id, BigDecimal valor) {
        gerente();
        Produto p = produtos.buscar(id).orElseThrow(() -> new EntidadeNaoEncontradaException("Produto não encontrado."));
        BigDecimal anterior = p.getPreco();
        p.alterarPreco(valor);
        logs.salvar(new AuditoriaLog(sessao.usuarioAtual(), "Produto", id, "ALTERACAO_PRECO", "Preço " + anterior + " -> " + p.getPreco()));
    }

    public void inativarProduto(UUID id) {
        gerente();
        Produto p = produtos.buscar(id).orElseThrow(() -> new EntidadeNaoEncontradaException("Produto não encontrado."));
        p.inativar();
        log("Produto", id, "INATIVACAO", "Produto inativado: " + p.getNome());
    }

    public void inativarGarcom(String matricula) {
        gerente();
        Garcom g = garçons.buscar(matricula).orElseThrow(() -> new EntidadeNaoEncontradaException("Garçom não encontrado."));
        g.inativar();
        log("Garcom", g.getUsuario().getId(), "INATIVACAO", "Garçom inativado: " + matricula);
    }

    public void inativarMesa(int numero) {
        gerente();
        Mesa m = mesas.buscar(numero).orElseThrow(() -> new EntidadeNaoEncontradaException("Mesa não encontrada."));
        synchronized (m) {
            boolean aberta = comandas.listar().stream().anyMatch(c -> c.getMesa().getNumero() == numero && c.getStatus() == StatusComanda.ABERTA);
            m.inativar(aberta);
            log("Mesa", UUID.nameUUIDFromBytes(("mesa:" + numero).getBytes(java.nio.charset.StandardCharsets.UTF_8)), "INATIVACAO", "Mesa " + numero + " inativada.");
        }
    }

    public List<Mesa> mesas() {
        return mesas.listar();
    }

    public List<Garcom> garçons() {
        return garçons.listar();
    }

    public List<Produto> produtos() {
        return produtos.listar();
    }

    public List<Cliente> clientes() {
        return clientes.listar();
    }

    private void log(String e, UUID id, String a, String r) {
        logs.salvar(new AuditoriaLog(sessao.usuarioAtual(), e, id, a, r));
    }
}
