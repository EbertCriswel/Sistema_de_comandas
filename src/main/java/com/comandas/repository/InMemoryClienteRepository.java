package com.comandas.repository;

import com.comandas.domain.model.Cliente;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryClienteRepository implements ClienteRepository {
    private final Map<UUID, Cliente> dados = new ConcurrentHashMap<>();

    public synchronized void salvar(Cliente c) {
        boolean duplicado = dados.values().stream().filter(x -> !x.getId().equals(c.getId())).anyMatch(x -> x.getCpf().equals(c.getCpf()) || x.getEmail().equalsIgnoreCase(c.getEmail()));
        if (duplicado) throw new IllegalArgumentException("CPF e e-mail devem ser únicos.");
        dados.put(c.getId(), c);
    }

    public Optional<Cliente> buscar(UUID id) {
        return Optional.ofNullable(dados.get(id));
    }

    public List<Cliente> listar() {
        return List.copyOf(dados.values());
    }
}
