package com.comandas.repository;

import com.comandas.domain.model.Garcom;

import java.util.List;
import java.util.Optional;

public interface GarcomRepository {
    void salvar(Garcom garcom);

    Optional<Garcom> buscar(String matricula);

    List<Garcom> listar();
}
