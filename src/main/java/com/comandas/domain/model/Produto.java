package com.comandas.domain.model;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;
import com.comandas.domain.enums.CategoriaProduto;

public class Produto {
    private final UUID id;
    private final String nome;
    private volatile String descricao;
    private volatile CategoriaProduto categoria;
    private volatile BigDecimal preco;
    private volatile boolean ativo = true;

    public Produto(String nome, BigDecimal preco) {
        this(UUID.randomUUID(), nome, "", CategoriaProduto.OUTRO, preco, true);
    }

    public Produto(UUID id, String nome, BigDecimal preco) {
        this(id, nome, "", CategoriaProduto.OUTRO, preco, true);
    }

    public Produto(UUID id, String nome, BigDecimal preco, boolean ativo) {
        this(id, nome, "", CategoriaProduto.OUTRO, preco, ativo);
    }

    public Produto(String nome, String descricao, CategoriaProduto categoria, BigDecimal preco) {
        this(UUID.randomUUID(), nome, descricao, categoria, preco, true);
    }

    public Produto(UUID id, String nome, String descricao, CategoriaProduto categoria, BigDecimal preco, boolean ativo) {
        this.id = Objects.requireNonNull(id);
        if (nome == null || nome.trim().isEmpty()) throw new IllegalArgumentException("Nome do produto obrigatório.");
        this.nome = nome.trim();
        this.descricao = descricao == null ? "" : descricao.trim();
        this.categoria = Objects.requireNonNull(categoria);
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

    public String getDescricao() {
        return descricao;
    }

    public CategoriaProduto getCategoria() {
        return categoria;
    }

    public synchronized void atualizarDetalhes(String descricao, CategoriaProduto categoria) {
        this.descricao = descricao == null ? "" : descricao.trim();
        this.categoria = Objects.requireNonNull(categoria);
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
