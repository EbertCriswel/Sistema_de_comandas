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
        return cadastrarProduto(nome, "", CategoriaProduto.OUTRO, preco);
    }

    public Produto cadastrarProduto(String nome, String descricao, CategoriaProduto categoria, BigDecimal preco) {
        gerente();
        Produto p = new Produto(nome, descricao, categoria, preco);
        produtos.salvar(p);
        return p;
    }

    public Cliente cadastrarCliente(Cliente c) {
        gerente();
        clientes.salvar(c);
        return c;
    }

    public Garcom cadastrarGarcom(String matricula, String nome, Turno turno, Usuario usuario) {
        return cadastrarGarcom(matricula, nome, "", turno, usuario);
    }

    public synchronized Garcom cadastrarGarcom(String matricula, String nome, String telefone, Turno turno, Usuario usuario) {
        gerente();
        Garcom g = new Garcom(matricula, nome, telefone, turno, usuario);
        garçons.salvar(g);
        return g;
    }



public synchronized void atualizarGarcom(
        String matriculaAtual,
        String novaMatricula,
        String nome,
        String login,
        String telefone,
        Turno turno
) {
    gerente();

    if (matriculaAtual == null || matriculaAtual.isBlank()) {
        throw new RegraNegocioException("Matrícula atual obrigatória.");
    }

    String antiga = matriculaAtual.trim();

    Garcom garcom = garçons.buscar(antiga)
            .orElseThrow(() ->
                    new EntidadeNaoEncontradaException("Garçom não encontrado.")
            );

    String nova = novaMatricula == null ? "" : novaMatricula.trim();

    if (nova.isBlank()) {
        throw new RegraNegocioException("Nova matrícula obrigatória.");
    }

    Garcom existente = garçons.buscar(nova).orElse(null);

    if (existente != null && existente != garcom) {
        throw new RegraNegocioException(
                "A nova matrícula já pertence a outro funcionário."
        );
    }

    // Guarda os dados anteriores para permitir rollback.
    String nomeAnterior = garcom.getNome();
    String telefoneAnterior = garcom.getTelefone();
    Turno turnoAnterior = garcom.getTurno();
    String loginAnterior = garcom.getUsuario().getLogin();

    try {
        // Atualiza o mesmo objeto Garcom.
        garcom.atualizarDados(
                nova,
                nome,
                telefone,
                turno
        );

        // Atualiza o mesmo objeto Usuario, sem criar outro.
        garcom.getUsuario().atualizarDados(
                nome,
                login
        );

        // Atualiza a chave no repositório, se a matrícula mudou.
        garçons.salvar(garcom);

        log(
                "Garcom",
                garcom.getUsuario().getId(),
                "ATUALIZACAO",
                "Garçom atualizado: matrícula " + antiga + " -> " + nova
        );

    } catch (RuntimeException exception) {

        // Restaura os dados do Garcom.
        garcom.atualizarDados(
                antiga,
                nomeAnterior,
                telefoneAnterior,
                turnoAnterior
        );

        // Restaura os dados do Usuario.
        garcom.getUsuario().atualizarDados(
                nomeAnterior,
                loginAnterior
        );

        // Tenta restaurar também a chave do repositório.
        try {
            garçons.salvar(garcom);
        } catch (RuntimeException rollbackException) {
            exception.addSuppressed(rollbackException);
        }

        throw exception;
    }
}



    public synchronized Usuario cadastrarUsuario(String nome, String login, PerfilUsuario perfil, char[] senha) {
        gerente();
        Usuario usuario = new Usuario(nome, login, perfil);
        usuario.configurarSenha(senha);
        sessao.adicionarUsuario(usuario);
        return usuario;
    }

    public synchronized Usuario cadastrarFuncionario(String nome, String login, PerfilUsuario perfil, char[] senha,
                                                       String matricula, String telefone, Turno turno) {
        gerente();
        Usuario usuario = new Usuario(nome, login, perfil);
        usuario.configurarSenha(senha);
        Garcom garcom = null;
        if (perfil == PerfilUsuario.GARCOM) {
            garcom = new Garcom(matricula, nome, telefone, turno, usuario);
            if (garçons.buscar(matricula.trim()).isPresent())
                throw new IllegalArgumentException("Matrícula de garçom já cadastrada.");
        }

        sessao.adicionarUsuario(usuario);
        try {
            if (garcom != null) garçons.salvar(garcom);
        } catch (RuntimeException exception) {
            sessao.removerUsuario(usuario.getId());
            throw exception;
        }
        return usuario;
    }

    public void alterarSenhaUsuario(UUID usuarioId, char[] senha) {
        gerente();
        sessao.configurarSenha(usuarioId, senha);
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
        g.getUsuario().inativar();
        log("Garcom", g.getUsuario().getId(), "INATIVACAO", "Garçom inativado: " + matricula);
    }

    public void inativarUsuario(UUID usuarioId) {
        gerente();
        Usuario usuario = sessao.usuarios().stream().filter(u -> u.getId().equals(usuarioId)).findFirst()
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Funcionário não encontrado."));
        if (sessao.usuarioAtual().getId().equals(usuarioId))
            throw new RegraNegocioException("Não é possível inativar a própria conta durante esta sessão.");
        usuario.inativar();
        garçons.listar().stream().filter(g -> g.getUsuario().getId().equals(usuarioId)).forEach(Garcom::inativar);
        log("Usuario", usuarioId, "INATIVACAO_ACESSO", "Acesso inativado para " + usuario.getNome());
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
