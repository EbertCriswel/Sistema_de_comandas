package com.comandas.domain.model;

import com.comandas.domain.enums.*;
import com.comandas.domain.exception.EstadoInvalidoException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

public class Comanda {
    private final UUID id;
    private final Mesa mesa;
    private final Garcom garcom;
    private final Cliente cliente;
    private final Instant abertaEm;
    private final List<Pedido> pedidos = new ArrayList<>();
    private StatusComanda status = StatusComanda.ABERTA;
    private Pagamento pagamento;
    private Instant encerradaEm;
    private String motivoCancelamento;

    public Comanda(Mesa mesa, Garcom garcom, Cliente cliente) {
        this(UUID.randomUUID(), mesa, garcom, cliente, Instant.now(), new ArrayList<>(),
                StatusComanda.ABERTA, null, null, null, true);
    }

    private Comanda(UUID id, Mesa mesa, Garcom garcom, Cliente cliente, Instant abertaEm, List<Pedido> pedidos,
                    StatusComanda status, Pagamento pagamento, Instant encerradaEm, String motivoCancelamento,
                    boolean validarAtivos) {
        this.id = Objects.requireNonNull(id);
        this.mesa = Objects.requireNonNull(mesa);
        this.garcom = Objects.requireNonNull(garcom);
        this.cliente = cliente;
        if (validarAtivos && (!mesa.isAtivo() || !garcom.isAtivo()))
            throw new IllegalArgumentException("Mesa e garçom devem estar ativos.");
        this.abertaEm = Objects.requireNonNull(abertaEm);
        this.pedidos.addAll(pedidos);
        this.status = Objects.requireNonNull(status);
        this.pagamento = pagamento;
        this.encerradaEm = encerradaEm;
        this.motivoCancelamento = motivoCancelamento;
    }

    public static Comanda restaurar(UUID id, Mesa mesa, Garcom garcom, Cliente cliente, Instant abertaEm,
                                    List<Pedido> pedidos, StatusComanda status, Pagamento pagamento,
                                    Instant encerradaEm, String motivoCancelamento) {
        return new Comanda(id, mesa, garcom, cliente, abertaEm, pedidos, status, pagamento, encerradaEm,
                motivoCancelamento, false);
    }

    private void exigirAberta() {
        if (status != StatusComanda.ABERTA) throw new EstadoInvalidoException("A comanda não está aberta.");
    }

    public synchronized Pedido adicionarPedido() {
        exigirAberta();
        Pedido p = new Pedido();
        pedidos.add(p);
        return p;
    }

    public synchronized void cancelarPedido(UUID pedidoId) {
        exigirAberta();
        pedido(pedidoId).cancelar();
        invalidarPagamentoPendente();
    }

    public synchronized ItemPedido adicionarItem(UUID pedidoId, Produto produto, int qtd) {
        exigirAberta();
        if (!produto.isAtivo()) throw new IllegalArgumentException("Produto inativo não pode ser incluído.");
        Pedido p = pedido(pedidoId);
        ItemPedido i = new ItemPedido(produto, qtd);
        p.adicionarItem(i);
        invalidarPagamentoPendente();
        return i;
    }

    public synchronized void removerItem(UUID pedidoId, UUID itemId) {
        exigirAberta();
        pedido(pedidoId).removerItem(itemId);
        invalidarPagamentoPendente();
    }

    public synchronized void alterarQuantidadeItem(UUID pedidoId, UUID itemId, int quantidade) {
        exigirAberta();
        pedido(pedidoId).alterarQuantidade(itemId, quantidade);
        invalidarPagamentoPendente();
    }

    private Pedido pedido(UUID id) {
        return pedidos.stream().filter(p -> p.getId().equals(id)).findFirst().orElseThrow(() -> new IllegalArgumentException("Pedido não encontrado."));
    }

    private void invalidarPagamentoPendente() {
        if (pagamento != null && pagamento.getSituacao() == SituacaoPagamento.PENDENTE) pagamento.cancelar();
    }

    public synchronized BigDecimal calcularTotal() {
        return pedidos.stream().filter(p -> p.getStatus() == StatusPedido.ATIVO).flatMap(p -> p.getItens().stream()).map(ItemPedido::calcularSubtotal).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add).setScale(2);
    }

    public synchronized void registrarPagamento(Pagamento novo) {
        exigirAberta();
        if (pagamento != null && pagamento.getSituacao() != SituacaoPagamento.CANCELADO)
            throw new EstadoInvalidoException("Já existe pagamento vinculado.");
        if (novo.getValor().compareTo(calcularTotal()) != 0)
            throw new IllegalArgumentException("Valor do pagamento deve ser igual ao total atual.");
        pagamento = Objects.requireNonNull(novo);
    }

    public synchronized void fechar() {
        exigirAberta();
        if (calcularTotal().signum() == 0) throw new EstadoInvalidoException("Comanda sem itens não pode ser fechada.");
        if (pagamento == null || pagamento.getSituacao() != SituacaoPagamento.PAGO || pagamento.getValor().compareTo(calcularTotal()) != 0)
            throw new EstadoInvalidoException("É necessário pagamento PAGO no valor exato do total.");
        status = StatusComanda.FECHADA;
        encerradaEm = Instant.now();
    }

    public synchronized void cancelar(String motivo) {
        exigirAberta();
        if (motivo == null || motivo.trim().isEmpty())
            throw new IllegalArgumentException("Motivo de cancelamento obrigatório.");
        if (pagamento != null) pagamento.cancelar();
        motivoCancelamento = motivo.trim();
        status = StatusComanda.CANCELADA;
        encerradaEm = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Mesa getMesa() {
        return mesa;
    }

    public Garcom getGarcom() {
        return garcom;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public synchronized StatusComanda getStatus() {
        return status;
    }

    public synchronized List<Pedido> getPedidos() {
        return List.copyOf(pedidos);
    }

    public synchronized Optional<Pagamento> getPagamento() {
        return Optional.ofNullable(pagamento);
    }

    public Instant getAbertaEm() {
        return abertaEm;
    }

    public synchronized Instant getEncerradaEm() {
        return encerradaEm;
    }

    public synchronized String getMotivoCancelamento() {
        return motivoCancelamento;
    }
}
