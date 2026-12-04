package com.comandas.service;

import com.comandas.domain.enums.*;
import com.comandas.domain.exception.*;
import com.comandas.domain.model.*;
import com.comandas.repository.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ComandaService {
    private final MesaRepository mesas;
    private final GarcomRepository garçons;
    private final ProdutoRepository produtos;
    private final ComandaRepository comandas;
    private final AuditoriaRepository auditoria;
    private final SessaoService sessao;
    private final Map<Integer, Object> locksMesa = new ConcurrentHashMap<>();

    public ComandaService(MesaRepository mesas, GarcomRepository garçons, ProdutoRepository produtos, ComandaRepository comandas, AuditoriaRepository auditoria, SessaoService sessao) {
        this.mesas = mesas;
        this.garçons = garçons;
        this.produtos = produtos;
        this.comandas = comandas;
        this.auditoria = auditoria;
        this.sessao = sessao;
    }

    public Comanda abrir(int numeroMesa, String matricula) {
        return abrir(numeroMesa, matricula, null);
    }

    public Comanda abrir(int numeroMesa, String matricula, Cliente cliente) {
        sessao.exigir(PerfilUsuario.GARCOM, PerfilUsuario.GERENTE, PerfilUsuario.ADMIN);
        synchronized (locksMesa.computeIfAbsent(numeroMesa, n -> new Object())) {
            synchronized (mesas.buscar(numeroMesa).orElseThrow(() -> new EntidadeNaoEncontradaException("Mesa não encontrada."))) {
                Mesa mesa = mesas.buscar(numeroMesa).orElseThrow(() -> new EntidadeNaoEncontradaException("Mesa não encontrada."));
                Garcom garcom = garçons.buscar(matricula).orElseThrow(() -> new EntidadeNaoEncontradaException("Garçom não encontrado."));
                if (!mesa.isAtivo() || !garcom.isAtivo())
                    throw new RegraNegocioException("Mesa e garçom devem estar ativos.");
                if (comandas.listar().stream().anyMatch(c -> c.getMesa().getNumero() == numeroMesa && c.getStatus() == StatusComanda.ABERTA))
                    throw new MesaOcupadaException("Mesa " + numeroMesa + " já possui comanda aberta.");
                Comanda c = new Comanda(mesa, garcom, cliente);
                comandas.salvar(c);
                log(c, "ABERTURA", "Comanda aberta na mesa " + numeroMesa);
                return c;
            }
        }
    }

    public Pedido adicionarPedido(UUID id) {
        sessao.exigir(PerfilUsuario.GARCOM, PerfilUsuario.GERENTE, PerfilUsuario.ADMIN);
        return obter(id).adicionarPedido();
    }

    public ItemPedido adicionarItem(UUID id, UUID pedidoId, UUID produtoId, int quantidade) {
        sessao.exigir(PerfilUsuario.GARCOM, PerfilUsuario.GERENTE, PerfilUsuario.ADMIN);
        Produto p = produtos.buscar(produtoId).orElseThrow(() -> new EntidadeNaoEncontradaException("Produto não encontrado."));
        return obter(id).adicionarItem(pedidoId, p, quantidade);
    }

    public void cancelarPedido(UUID id, UUID pedidoId) {
        sessao.exigir(PerfilUsuario.GARCOM, PerfilUsuario.GERENTE, PerfilUsuario.ADMIN);
        obter(id).cancelarPedido(pedidoId);
    }

    public void removerItem(UUID id, UUID pedidoId, UUID itemId) {
        sessao.exigir(PerfilUsuario.GARCOM, PerfilUsuario.GERENTE, PerfilUsuario.ADMIN);
        obter(id).removerItem(pedidoId, itemId);
    }

    public void alterarQuantidadeItem(UUID id, UUID pedidoId, UUID itemId, int quantidade) {
        sessao.exigir(PerfilUsuario.GARCOM, PerfilUsuario.GERENTE, PerfilUsuario.ADMIN);
        obter(id).alterarQuantidadeItem(pedidoId, itemId, quantidade);
    }

    public Pagamento registrarPagamento(UUID id, FormaPagamento forma, BigDecimal valor) {
        sessao.exigir(PerfilUsuario.CAIXA, PerfilUsuario.GERENTE, PerfilUsuario.ADMIN);
        Comanda c = obter(id);
        Pagamento p = new Pagamento(forma, valor);
        c.registrarPagamento(p);
        log(c, "REGISTRO_PAGAMENTO", "Pagamento pendente de " + p.getValor());
        return p;
    }

    public void confirmarPagamento(UUID id) {
        sessao.exigir(PerfilUsuario.CAIXA, PerfilUsuario.GERENTE, PerfilUsuario.ADMIN);
        Comanda c = obter(id);
        Pagamento p = c.getPagamento().orElseThrow(() -> new EstadoInvalidoException("Pagamento inexistente."));
        if (p.getSituacao() != SituacaoPagamento.PENDENTE)
            throw new EstadoInvalidoException("Pagamento pendente inválido; registre novamente.");
        if (p.getValor().compareTo(c.calcularTotal()) != 0) {
            p.cancelar();
            throw new EstadoInvalidoException("Total mudou. Pagamento cancelado; registre novamente.");
        }
        p.confirmar(sessao.usuarioAtual());
        log(c, "CONFIRMACAO_PAGAMENTO", "Pagamento confirmado.");
    }

    public void fechar(UUID id) {
        sessao.exigir(PerfilUsuario.CAIXA, PerfilUsuario.GERENTE, PerfilUsuario.ADMIN);
        Comanda c = obter(id);
        int pontos = c.getCliente() == null ? 0
                : c.calcularTotal().setScale(0, RoundingMode.FLOOR).intValueExact();
        c.fechar();
        log(c, "FECHAMENTO", "Comanda fechada. Total " + c.calcularTotal());
        if (c.getCliente() != null && pontos > 0) {
            c.getCliente().adicionarPontosFidelidade(pontos);
            log(c, "PONTOS_FIDELIDADE", pontos + " pontos acumulados para " + c.getCliente().getNome());
        }
    }

    public void cancelar(UUID id, String motivo) {
        sessao.exigir(PerfilUsuario.GERENTE, PerfilUsuario.ADMIN);
        Comanda c = obter(id);
        c.cancelar(motivo);
        log(c, "CANCELAMENTO", "Comanda cancelada: " + motivo.trim());
    }

    public Comanda obter(UUID id) {
        return comandas.buscar(id).orElseThrow(() -> new EntidadeNaoEncontradaException("Comanda não encontrada."));
    }

    public List<Comanda> listar() {
        return comandas.listar();
    }

    public Optional<Comanda> abertaNaMesa(int n) {
        return comandas.listar().stream().filter(c -> c.getMesa().getNumero() == n && c.getStatus() == StatusComanda.ABERTA).findFirst();
    }

    public AuditoriaRepository auditoriaRepository() {
        return auditoria;
    }

    private void log(Comanda c, String acao, String resumo) {
        auditoria.salvar(new AuditoriaLog(sessao.usuarioAtual(), "Comanda", c.getId(), acao, resumo));
    }
}
