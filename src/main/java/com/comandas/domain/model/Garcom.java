package com.comandas.domain.model;

import com.comandas.domain.enums.PerfilUsuario;
import com.comandas.domain.enums.Turno;

import java.util.Objects;

public class Garcom {
    private String matricula;
    private String nome;
    private String telefone;
    private Turno turno;

    private final Usuario usuario;
    private volatile boolean ativo;

    public Garcom(String matricula, String nome, Turno turno, Usuario usuario) {
        this(matricula, nome, "", turno, usuario, true);
    }

    public Garcom(String matricula, String nome, Turno turno, Usuario usuario, boolean ativo) {
        this(matricula, nome, "", turno, usuario, ativo);
    }

    public Garcom(String matricula, String nome, String telefone, Turno turno, Usuario usuario) {
        this(matricula, nome, telefoneObrigatorio(telefone), turno, usuario, true);
    }

    private static String telefoneObrigatorio(String telefone) {
        String digitos = telefone == null ? "" : telefone.replaceAll("\\D", "");
        if (digitos.length() < 10 || digitos.length() > 11)
            throw new IllegalArgumentException("Telefone deve conter DDD e número (10 ou 11 dígitos).");
        return digitos;
    }

    public Garcom(String matricula, String nome, String telefone, Turno turno, Usuario usuario, boolean ativo) {
        if (matricula == null || matricula.trim().isEmpty() || nome == null || nome.trim().isEmpty())
            throw new IllegalArgumentException("Matrícula e nome são obrigatórios.");
        this.matricula = matricula.trim();
        this.nome = nome.trim();
        this.telefone = validarTelefone(telefone);
        this.turno = Objects.requireNonNull(turno);
        this.usuario = Objects.requireNonNull(usuario);
        this.ativo = ativo;
        if (usuario.getPerfil() != PerfilUsuario.GARCOM)
            throw new IllegalArgumentException("Usuário do garçom deve ter perfil GARCOM.");
    }

    private static String validarTelefone(String telefone) {
        String digitos = telefone == null ? "" : telefone.replaceAll("\\D", "");
        if (!digitos.isEmpty() && (digitos.length() < 10 || digitos.length() > 11))
            throw new IllegalArgumentException("Telefone deve conter DDD e número (10 ou 11 dígitos).");
        return digitos;
    }

    public synchronized void atualizarDados(
        String matricula,
        String nome,
        String telefone,
        Turno turno
) {
    if (matricula == null || matricula.isBlank()) {
        throw new IllegalArgumentException("Matrícula obrigatória.");
    }

    if (nome == null || nome.isBlank()) {
        throw new IllegalArgumentException("Nome obrigatório.");
    }

    this.matricula = matricula.trim();
    this.nome = nome.trim();
    this.telefone = validarTelefone(telefone);
    this.turno = Objects.requireNonNull(turno, "Turno obrigatório.");
}

    public String getMatricula() {
        return matricula;
    }

    public String getNome() {
        return nome;
    }

    public String getTelefone() {
        return telefone;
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
