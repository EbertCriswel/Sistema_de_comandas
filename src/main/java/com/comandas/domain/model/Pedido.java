package com.comandas.domain.model;

import com.comandas.domain.enums.StatusPedido;
import com.comandas.domain.exception.EstadoInvalidoException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Pedido {
    private final UUID id;
    private final Instant criadoEm;
    private final List<ItemPedido> itens = new ArrayList<>();
    private StatusPedido status = StatusPedido.ATIVO;

    public Pedido() {
        this(UUID.randomUUID(), Instant.now(), List.of(), StatusPedido.ATIVO);
    }

    private Pedido(UUID id, Instant criadoEm, List<ItemPedido> itens, StatusPedido status) {
        this.id = id;
        this.criadoEm = criadoEm;
        this.itens.addAll(itens);
        this.status = status;
    }

    public static Pedido restaurar(UUID id, Instant criadoEm, List<ItemPedido> itens, StatusPedido status) {
        return new Pedido(id, criadoEm, itens, status);
    }

    public UUID getId() {
        return id;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public synchronized StatusPedido getStatus() {
        return status;
    }

    public synchronized List<ItemPedido> getItens() {
        return List.copyOf(itens);
    }

    synchronized void adicionarItem(ItemPedido item) {
        if (status != StatusPedido.ATIVO) throw new EstadoInvalidoException("Pedido cancelado não pode ser alterado.");
        itens.add(item);
    }

    synchronized void removerItem(UUID itemId) {
        if (status != StatusPedido.ATIVO) throw new EstadoInvalidoException("Pedido cancelado não pode ser alterado.");
        if (!itens.removeIf(item -> item.getId().equals(itemId)))
            throw new IllegalArgumentException("Item não encontrado no pedido.");
    }

    synchronized void alterarQuantidade(UUID itemId, int quantidade) {
        if (status != StatusPedido.ATIVO) throw new EstadoInvalidoException("Pedido cancelado não pode ser alterado.");
        itens.stream().filter(item -> item.getId().equals(itemId)).findFirst().orElseThrow(() -> new IllegalArgumentException("Item não encontrado no pedido.")).alterarQuantidade(quantidade);
    }

    synchronized void cancelar() {
        status = StatusPedido.CANCELADO;
    }
}
