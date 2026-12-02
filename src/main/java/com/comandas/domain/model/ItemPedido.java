package com.comandas.domain.model;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

public class ItemPedido {
    private final UUID id;
    private final Produto produto;
    private int quantidade;
    private final BigDecimal valorUnitario;

    public ItemPedido(Produto produto, int quantidade) {
        this(UUID.randomUUID(), produto, quantidade, produto.getPreco());
    }

    public ItemPedido(UUID id, Produto produto, int quantidade, BigDecimal valorUnitario) {
        this.id = Objects.requireNonNull(id);
        this.produto = Objects.requireNonNull(produto);
        if (quantidade <= 0) throw new IllegalArgumentException("Quantidade deve ser maior que zero.");
        this.quantidade = quantidade;
        this.valorUnitario = Valores.dinheiro(valorUnitario);
    }

    public UUID getId() {
        return id;
    }

    public Produto getProduto() {
        return produto;
    }

    public synchronized int getQuantidade() {
        return quantidade;
    }

    public BigDecimal getValorUnitario() {
        return valorUnitario;
    }

    synchronized void alterarQuantidade(int quantidade) {
        if (quantidade <= 0) throw new IllegalArgumentException("Quantidade deve ser maior que zero.");
        this.quantidade = quantidade;
    }

    public synchronized BigDecimal calcularSubtotal() {
        return valorUnitario.multiply(BigDecimal.valueOf(quantidade)).setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
