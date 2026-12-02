package com.comandas.repository;

import com.comandas.domain.model.Mesa;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryMesaRepository implements MesaRepository {
    private final Map<Integer, Mesa> dados = new ConcurrentHashMap<>();

    public synchronized void salvar(Mesa m) {
        Mesa existente = dados.get(m.getNumero());
        if (existente != null && existente != m) throw new IllegalArgumentException("Número de mesa duplicado.");
        dados.put(m.getNumero(), m);
    }

    public Optional<Mesa> buscar(int n) {
        return Optional.ofNullable(dados.get(n));
    }

    public List<Mesa> listar() {
        return dados.values().stream().sorted(Comparator.comparingInt(Mesa::getNumero)).toList();
    }
}
