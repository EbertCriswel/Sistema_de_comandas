package com.comandas.repository;

import com.comandas.domain.model.Produto;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryProdutoRepository implements ProdutoRepository {
    private final Map<UUID, Produto> dados = new ConcurrentHashMap<>();

    public void salvar(Produto p) {
        dados.put(p.getId(), p);
    }

    public Optional<Produto> buscar(UUID id) {
        return Optional.ofNullable(dados.get(id));
    }

    public List<Produto> listar() {
        return dados.values().stream().sorted(Comparator.comparing(Produto::getNome)).toList();
    }
}
