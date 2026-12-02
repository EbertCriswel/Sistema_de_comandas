package com.comandas.repository;

import com.comandas.domain.model.Produto;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProdutoRepository {
    void salvar(Produto produto);

    Optional<Produto> buscar(UUID id);

    List<Produto> listar();
}
