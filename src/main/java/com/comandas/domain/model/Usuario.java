package com.comandas.domain.model;

import com.comandas.domain.enums.PerfilUsuario;

import java.util.Objects;
import java.util.UUID;

public class Usuario {
    private final UUID id;
    private final String nome, login;
    private final PerfilUsuario perfil;
    private volatile boolean ativo = true;

    public Usuario(String nome, String login, PerfilUsuario perfil) {
        this(UUID.randomUUID(), nome, login, perfil);
    }

    public Usuario(UUID id, String nome, String login, PerfilUsuario perfil) {
        this(id, nome, login, perfil, true);
    }

    public Usuario(UUID id, String nome, String login, PerfilUsuario perfil, boolean ativo) {
        this.id = Objects.requireNonNull(id);
        this.nome = texto(nome, "Nome");
        this.login = texto(login, "Login");
        this.perfil = Objects.requireNonNull(perfil);
        this.ativo = ativo;
    }

    private static String texto(String s, String campo) {
        if (s == null || s.trim().isEmpty()) throw new IllegalArgumentException(campo + " obrigatório.");
        return s.trim();
    }

    public UUID getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getLogin() {
        return login;
    }

    public PerfilUsuario getPerfil() {
        return perfil;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void inativar() {
        ativo = false;
    }

    @Override
    public String toString() {
        return nome + " (" + perfil + ")";
    }
}
