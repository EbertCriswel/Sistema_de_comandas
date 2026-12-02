package com.comandas.domain.model;

import com.comandas.domain.enums.FormaPagamento;
import com.comandas.domain.enums.SituacaoPagamento;
import com.comandas.domain.exception.EstadoInvalidoException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class Pagamento {
    private final UUID id;
    private final FormaPagamento forma;
    private final BigDecimal valor;
    private final Instant registradoEm;
    private SituacaoPagamento situacao = SituacaoPagamento.PENDENTE;
    private Usuario registradoPor;

    public Pagamento(FormaPagamento forma, BigDecimal valor) {
        this(UUID.randomUUID(), forma, valor, SituacaoPagamento.PENDENTE, null, Instant.now());
    }

    private Pagamento(UUID id, FormaPagamento forma, BigDecimal valor, SituacaoPagamento situacao,
                      Usuario registradoPor, Instant registradoEm) {
        this.id = Objects.requireNonNull(id);
        this.forma = Objects.requireNonNull(forma);
        this.valor = Valores.dinheiro(valor);
        if (this.valor.signum() <= 0) throw new IllegalArgumentException("Pagamento deve ser positivo.");
        this.situacao = Objects.requireNonNull(situacao);
        this.registradoPor = registradoPor;
        this.registradoEm = Objects.requireNonNull(registradoEm);
    }

    public static Pagamento restaurar(UUID id, FormaPagamento forma, BigDecimal valor, SituacaoPagamento situacao,
                                      Usuario registradoPor, Instant registradoEm) {
        return new Pagamento(id, forma, valor, situacao, registradoPor, registradoEm);
    }

    public synchronized void confirmar(Usuario usuario) {
        if (situacao != SituacaoPagamento.PENDENTE) throw new EstadoInvalidoException("Pagamento não está pendente.");
        registradoPor = Objects.requireNonNull(usuario);
        situacao = SituacaoPagamento.PAGO;
    }

    public synchronized void cancelar() {
        if (situacao == SituacaoPagamento.PENDENTE) situacao = SituacaoPagamento.CANCELADO;
    }

    public UUID getId() {
        return id;
    }

    public FormaPagamento getForma() {
        return forma;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public synchronized SituacaoPagamento getSituacao() {
        return situacao;
    }

    public synchronized Usuario getRegistradoPor() {
        return registradoPor;
    }

    public Instant getRegistradoEm() {
        return registradoEm;
    }
}
