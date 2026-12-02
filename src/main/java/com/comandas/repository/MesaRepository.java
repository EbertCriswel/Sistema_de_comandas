package com.comandas.repository;

import com.comandas.domain.model.Mesa;

import java.util.List;
import java.util.Optional;

public interface MesaRepository {
    void salvar(Mesa mesa);

    Optional<Mesa> buscar(int numero);

    List<Mesa> listar();
}
