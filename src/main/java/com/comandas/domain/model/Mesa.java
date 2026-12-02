package com.comandas.domain.model;

import com.comandas.domain.enums.EstadoMesa;
import com.comandas.domain.exception.RegraNegocioException;

import java.util.Objects;

public class Mesa {
    private final int numero, capacidade;
    private final String localizacao;
    private volatile boolean ativo = true;

    public Mesa(int numero, String localizacao, int capacidade) {
        this(numero, localizacao, capacidade, true);
    }

    public Mesa(int numero, String localizacao, int capacidade, boolean ativo) {
        if (numero <= 0) throw new IllegalArgumentException("Número da mesa deve ser positivo.");
        if (localizacao == null || localizacao.trim().isEmpty())
            throw new IllegalArgumentException("Localização obrigatória.");
        if (capacidade <= 0) throw new IllegalArgumentException("Capacidade deve ser positiva.");
        this.numero = numero;
        this.localizacao = localizacao.trim();
        this.capacidade = capacidade;
        this.ativo = ativo;
    }

    public int getNumero() {
        return numero;
    }

    public String getLocalizacao() {
        return localizacao;
    }

    public int getCapacidade() {
        return capacidade;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public synchronized void inativar(boolean possuiComandaAberta) {
        if (possuiComandaAberta) throw new RegraNegocioException("Não é possível inativar mesa com comanda aberta.");
        ativo = false;
    }

    public EstadoMesa estado(boolean ocupada) {
        return !ativo ? EstadoMesa.INATIVA : ocupada ? EstadoMesa.OCUPADA : EstadoMesa.LIVRE;
    }

    @Override
    public String toString() {
        return "Mesa " + numero + " — " + localizacao;
    }
}
