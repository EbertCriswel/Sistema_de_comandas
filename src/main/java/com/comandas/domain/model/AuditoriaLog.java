package com.comandas.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class AuditoriaLog {
    private final UUID id;
    private final Instant quando;
    private final Usuario usuario;
    private final String entidade, acao, resumo;
    private final UUID entidadeId;

    public AuditoriaLog(Usuario usuario, String entidade, UUID entidadeId, String acao, String resumo) {
        this(UUID.randomUUID(), Instant.now(), usuario, entidade, entidadeId, acao, resumo);
    }

    private AuditoriaLog(UUID id, Instant quando, Usuario usuario, String entidade, UUID entidadeId,
                         String acao, String resumo) {
        this.id = Objects.requireNonNull(id);
        this.quando = Objects.requireNonNull(quando);
        this.usuario = Objects.requireNonNull(usuario);
        this.entidade = Objects.requireNonNull(entidade);
        this.entidadeId = Objects.requireNonNull(entidadeId);
        this.acao = Objects.requireNonNull(acao);
        this.resumo = Objects.requireNonNull(resumo);
    }

    public static AuditoriaLog restaurar(UUID id, Instant quando, Usuario usuario, String entidade,
                                         UUID entidadeId, String acao, String resumo) {
        return new AuditoriaLog(id, quando, usuario, entidade, entidadeId, acao, resumo);
    }

    public UUID getId() {
        return id;
    }

    public Instant getQuando() {
        return quando;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public String getEntidade() {
        return entidade;
    }

    public UUID getEntidadeId() {
        return entidadeId;
    }

    public String getAcao() {
        return acao;
    }

    public String getResumo() {
        return resumo;
    }
}
