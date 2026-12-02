package com.comandas.domain.exception;

public class EstadoInvalidoException extends RegraNegocioException {
    public EstadoInvalidoException(String mensagem) {
        super(mensagem);
    }
}
