package com.comandas.domain.model;

import com.comandas.domain.enums.PerfilUsuario;
import com.comandas.domain.enums.Turno;

import java.util.Objects;

public class Garcom {
    private final String matricula, nome;
    private final Turno turno;
    private final Usuario usuario;
    private volatile boolean ativo = true;

    public Garcom(String matricula, String nome, Turno turno, Usuario usuario) {
        this(matricula, nome, turno, usuario, true);
    }

    public Garcom(String matricula, String nome, Turno turno, Usuario usuario, boolean ativo) {
        if (matricula == null || matricula.trim().isEmpty() || nome == null || nome.trim().isEmpty())
            throw new IllegalArgumentException("Matrícula e nome são obrigatórios.");
        this.matricula = matricula.trim();
        this.nome = nome.trim();
        this.turno = Objects.requireNonNull(turno);
        this.usuario = Objects.requireNonNull(usuario);
        this.ativo = ativo;
        if (usuario.getPerfil() != PerfilUsuario.GARCOM)
            throw new IllegalArgumentException("Usuário do garçom deve ter perfil GARCOM.");
    }

    public String getMatricula() {
        return matricula;
    }

    public String getNome() {
        return nome;
    }

    public Turno getTurno() {
        return turno;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void inativar() {
        ativo = false;
    }

    @Override
    public String toString() {
        return nome + " (" + matricula + ")";
    }
}
