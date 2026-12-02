package com.comandas.repository;

import com.comandas.domain.model.AuditoriaLog;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;

public class InMemoryAuditoriaRepository implements AuditoriaRepository {
    private final Queue<AuditoriaLog> logs = new ConcurrentLinkedQueue<>();

    public void salvar(AuditoriaLog log) {
        logs.add(Objects.requireNonNull(log));
    }

    public List<AuditoriaLog> listar() {
        return List.copyOf(logs);
    }
}
