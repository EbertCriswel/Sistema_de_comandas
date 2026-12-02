package com.comandas.repository;

import com.comandas.domain.model.Comanda;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryComandaRepository implements ComandaRepository {
    private final Map<UUID, Comanda> dados = new ConcurrentHashMap<>();

    public void salvar(Comanda c) {
        dados.put(c.getId(), c);
    }

    public Optional<Comanda> buscar(UUID id) {
        return Optional.ofNullable(dados.get(id));
    }

    public List<Comanda> listar() {
        return List.copyOf(dados.values());
    }
}
