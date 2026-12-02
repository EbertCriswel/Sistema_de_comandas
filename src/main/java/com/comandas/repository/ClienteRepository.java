package com.comandas.repository;

import com.comandas.domain.model.Cliente;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClienteRepository {
    void salvar(Cliente cliente);

    Optional<Cliente> buscar(UUID id);

    List<Cliente> listar();
}
