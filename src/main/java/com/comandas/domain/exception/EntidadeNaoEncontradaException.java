package com.comandas.domain.exception;

public class EntidadeNaoEncontradaException extends RegraNegocioException {
    public EntidadeNaoEncontradaException(String mensagem) {
        super(mensagem);
    }
}
