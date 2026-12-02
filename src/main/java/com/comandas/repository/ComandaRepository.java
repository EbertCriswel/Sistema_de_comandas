package com.comandas.repository;

import com.comandas.domain.model.Comanda;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ComandaRepository {
    void salvar(Comanda comanda);

    Optional<Comanda> buscar(UUID id);

    List<Comanda> listar();
}
