
package com.comandas.repository;

import com.comandas.domain.model.Garcom;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryGarcomRepository implements GarcomRepository {

    private final Map<String, Garcom> dados = new ConcurrentHashMap<>();

    @Override
    public synchronized void salvar(Garcom g) {
        Objects.requireNonNull(g, "O garçom não pode ser nulo.");

        String novaMatricula = Objects.requireNonNull(
                g.getMatricula(),
                "A matrícula não pode ser nula."
        );

        // 1. Verifica se a nova matrícula pertence a outro funcionário.
        Garcom existente = dados.get(novaMatricula);

        if (existente != null && existente != g) {
            throw new IllegalArgumentException(
                    "Matrícula de garçom duplicada."
            );
        }

        // 2. Localiza e remove as chaves antigas do mesmo objeto.
        for (String chave : new ArrayList<>(dados.keySet())) {
            if (!chave.equals(novaMatricula) && dados.get(chave) == g) {
                dados.remove(chave, g);
            }
        }

        // 3. Registra a nova matrícula preservando o objeto original.
        dados.put(novaMatricula, g);
    }

    @Override
    public synchronized Optional<Garcom> buscar(String m) {
        return Optional.ofNullable(dados.get(m));
    }

    @Override
    public synchronized List<Garcom> listar() {
        return dados.values()
                .stream()
                .sorted(Comparator.comparing(Garcom::getMatricula))
                .toList();
    }
}
