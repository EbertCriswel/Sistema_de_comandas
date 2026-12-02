package com.comandas.repository;

import com.comandas.domain.model.Garcom;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryGarcomRepository implements GarcomRepository {
    private final Map<String, Garcom> dados = new ConcurrentHashMap<>();

    public synchronized void salvar(Garcom g) {
        Garcom existente = dados.get(g.getMatricula());
        if (existente != null && existente != g) throw new IllegalArgumentException("Matrícula de garçom duplicada.");
        dados.put(g.getMatricula(), g);
    }

    public Optional<Garcom> buscar(String m) {
        return Optional.ofNullable(dados.get(m));
    }

    public List<Garcom> listar() {
        return dados.values().stream().sorted(Comparator.comparing(Garcom::getMatricula)).toList();
    }
}
