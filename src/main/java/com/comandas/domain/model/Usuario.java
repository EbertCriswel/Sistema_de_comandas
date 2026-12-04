package com.comandas.domain.model;

import com.comandas.domain.enums.PerfilUsuario;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Objects;
import java.util.UUID;

public class Usuario {
    private static final int ITERACOES_HASH = 120_000;
    private static final int TAMANHO_SALT = 16;
    private static final int TAMANHO_HASH = 256;
    private static final SecureRandom RANDOM = new SecureRandom();
    private final UUID id;
    private String nome;
    private String login;
    private final PerfilUsuario perfil;
    private volatile boolean ativo = true;
    private volatile String credencial;

    public Usuario(String nome, String login, PerfilUsuario perfil) {
        this(UUID.randomUUID(), nome, login, perfil);
    }

    public Usuario(UUID id, String nome, String login, PerfilUsuario perfil) {
        this(id, nome, login, perfil, true);
    }

    public Usuario(UUID id, String nome, String login, PerfilUsuario perfil, boolean ativo) {
        this(id, nome, login, perfil, ativo, null);
    }

    public Usuario(UUID id, String nome, String login, PerfilUsuario perfil, boolean ativo, String credencial) {
        this.id = Objects.requireNonNull(id);
        this.nome = texto(nome, "Nome");
        this.login = texto(login, "Login");
        this.perfil = Objects.requireNonNull(perfil);
        this.ativo = ativo;
        this.credencial = credencial;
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

    public synchronized void configurarSenha(char[] senha) {
        if (senha == null || senha.length < 8)
            throw new IllegalArgumentException("A senha deve conter pelo menos 8 caracteres.");
        byte[] salt = new byte[TAMANHO_SALT];
        RANDOM.nextBytes(salt);
        byte[] hash = derivarHash(senha, salt);
        credencial = Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(hash);
    }

    public synchronized boolean verificarSenha(char[] senha) {
        if (senha == null || credencial == null) return false;
        String[] partes = credencial.split(":", 2);
        if (partes.length != 2) return false;
        try {
            byte[] salt = Base64.getDecoder().decode(partes[0]);
            byte[] esperado = Base64.getDecoder().decode(partes[1]);
            return MessageDigest.isEqual(esperado, derivarHash(senha, salt));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public synchronized void atualizarDados(String nome, String login) {
    this.nome = texto(nome, "Nome");
    this.login = texto(login, "Login");
    }

    public boolean possuiSenhaConfigurada() {
        return credencial != null && !credencial.isBlank();
    }

    public String getCredencialPersistida() {
        return credencial;
    }

    private static byte[] derivarHash(char[] senha, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(senha, salt, ITERACOES_HASH, TAMANHO_HASH);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Não foi possível proteger a senha.", e);
        } finally {
            spec.clearPassword();
        }
    }

    @Override
    public String toString() {
        return nome + " (" + perfil + ")";
    }
}
