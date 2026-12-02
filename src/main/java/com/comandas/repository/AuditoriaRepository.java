package com.comandas.repository;

import com.comandas.domain.model.AuditoriaLog;

import java.util.List;

public interface AuditoriaRepository {
    void salvar(AuditoriaLog log);

    List<AuditoriaLog> listar();
}
