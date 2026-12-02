package com.comandas.domain.exception;

public class AcessoNegadoException extends RegraNegocioException {
    public AcessoNegadoException(String mensagem) {
        super(mensagem);
    }
}
