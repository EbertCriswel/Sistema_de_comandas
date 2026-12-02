package com.comandas.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class Cliente {
    private final UUID id;
    private final String nome, cpf, email;
    private final boolean consentimentoLgpd;
    private final Instant dataConsentimento;

    public Cliente(String nome, String cpf, String email, boolean consentimentoLgpd) {
        this(UUID.randomUUID(), nome, cpf, email, consentimentoLgpd, Instant.now());
    }

    public Cliente(UUID id, String nome, String cpf, String email, boolean consentimentoLgpd, Instant dataConsentimento) {
        this.id = Objects.requireNonNull(id);
        if (nome == null || nome.trim().isEmpty()) throw new IllegalArgumentException("Nome obrigatório.");
        if (cpf == null || !cpf.matches("\\d{11}") || !cpfValido(cpf))
            throw new IllegalArgumentException("CPF inválido.");
        if (email == null || !email.trim().matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))
            throw new IllegalArgumentException("E-mail inválido.");
        if (!consentimentoLgpd) throw new IllegalArgumentException("Consentimento LGPD é obrigatório.");
        this.nome = nome.trim();
        this.cpf = cpf;
        this.email = email.trim().toLowerCase();
        this.consentimentoLgpd = true;
        this.dataConsentimento = Objects.requireNonNull(dataConsentimento);
    }

    private static boolean cpfValido(String cpf) {
        if (cpf.chars().distinct().count() == 1) return false;
        int soma = 0;
        for (int i = 0; i < 9; i++) soma += (cpf.charAt(i) - '0') * (10 - i);
        int d1 = (soma * 10) % 11;
        if (d1 == 10) d1 = 0;
        if (d1 != cpf.charAt(9) - '0') return false;
        soma = 0;
        for (int i = 0; i < 10; i++) soma += (cpf.charAt(i) - '0') * (11 - i);
        int d2 = (soma * 10) % 11;
        if (d2 == 10) d2 = 0;
        return d2 == cpf.charAt(10) - '0';
    }

    public UUID getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getCpf() {
        return cpf;
    }

    public String getEmail() {
        return email;
    }

    public boolean isConsentimentoLgpd() {
        return consentimentoLgpd;
    }

    public Instant getDataConsentimento() {
        return dataConsentimento;
    }
}
