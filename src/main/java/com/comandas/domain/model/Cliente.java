package com.comandas.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class Cliente {
    private final UUID id;
    private final String nome, cpf, telefone, email;
    private int pontosFidelidade;
    private final boolean consentimentoLgpd;
    private final Instant dataConsentimento;

    public Cliente(String nome, String cpf, String email, boolean consentimentoLgpd) {
        this(UUID.randomUUID(), nome, cpf, "", email, consentimentoLgpd, Instant.now(), 0);
    }

    public Cliente(UUID id, String nome, String cpf, String email, boolean consentimentoLgpd, Instant dataConsentimento) {
        this(id, nome, cpf, "", email, consentimentoLgpd, dataConsentimento, 0);
    }

    public Cliente(String nome, String cpf, String telefone, String email, boolean consentimentoLgpd) {
        this(UUID.randomUUID(), nome, cpf, telefoneObrigatorio(telefone), email, consentimentoLgpd, Instant.now(), 0);
    }

    private static String telefoneObrigatorio(String telefone) {
        String digitos = telefone == null ? "" : telefone.replaceAll("\\D", "");
        if (digitos.length() < 10 || digitos.length() > 11)
            throw new IllegalArgumentException("Telefone deve conter DDD e número (10 ou 11 dígitos).");
        return digitos;
    }

    public Cliente(UUID id, String nome, String cpf, String telefone, String email, boolean consentimentoLgpd,
                   Instant dataConsentimento, int pontosFidelidade) {
        this.id = Objects.requireNonNull(id);
        if (nome == null || nome.trim().isEmpty()) throw new IllegalArgumentException("Nome obrigatório.");
        if (cpf == null || !cpf.matches("\\d{11}") || !cpfValido(cpf))
            throw new IllegalArgumentException("CPF inválido.");
        if (email == null || !email.trim().matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))
            throw new IllegalArgumentException("E-mail inválido.");
        if (!consentimentoLgpd) throw new IllegalArgumentException("Consentimento LGPD é obrigatório.");
        this.nome = nome.trim();
        this.cpf = cpf;
        this.telefone = validarTelefone(telefone);
        this.email = email.trim().toLowerCase();
        this.consentimentoLgpd = true;
        this.dataConsentimento = Objects.requireNonNull(dataConsentimento);
        if (pontosFidelidade < 0) throw new IllegalArgumentException("Pontos de fidelidade não podem ser negativos.");
        this.pontosFidelidade = pontosFidelidade;
    }

    private static String validarTelefone(String telefone) {
        String digitos = telefone == null ? "" : telefone.replaceAll("\\D", "");
        if (!digitos.isEmpty() && (digitos.length() < 10 || digitos.length() > 11))
            throw new IllegalArgumentException("Telefone deve conter DDD e número (10 ou 11 dígitos).");
        return digitos;
    }

    public synchronized void adicionarPontosFidelidade(int pontos) {
        if (pontos < 0) throw new IllegalArgumentException("Pontos não podem ser negativos.");
        pontosFidelidade = Math.addExact(pontosFidelidade, pontos);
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

    public String getTelefone() {
        return telefone;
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

    public synchronized int getPontosFidelidade() {
        return pontosFidelidade;
    }

    @Override
    public String toString() {
        return nome;
    }
}
