package com.comandas.domain.model;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

public class Produto {
    private final UUID id;
    private final String nome;
    private volatile BigDecimal preco;
    private volatile boolean ativo = true;

    public Produto(String nome, BigDecimal preco) {
        this(UUID.randomUUID(), nome, preco);
    }

    public Produto(UUID id, String nome, BigDecimal preco) {
        this(id, nome, preco, true);
    }

    public Produto(UUID id, String nome, BigDecimal preco, boolean ativo) {
        this.id = Objects.requireNonNull(id);
        if (nome == null || nome.trim().isEmpty()) throw new IllegalArgumentException("Nome do produto obrigatório.");
        this.nome = nome.trim();
        setPrecoInterno(preco);
        this.ativo = ativo;
    }

    private void setPrecoInterno(BigDecimal valor) {
        BigDecimal v = Valores.dinheiro(valor);
        if (v.signum() <= 0) throw new IllegalArgumentException("Preço deve ser positivo.");
        preco = v;
    }

    public UUID getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public BigDecimal getPreco() {
        return preco;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public synchronized void alterarPreco(BigDecimal valor) {
        setPrecoInterno(valor);
    }

    public void inativar() {
        ativo = false;
    }

    @Override
    public String toString() {
        return nome + " — R$ " + preco;
    }
}
