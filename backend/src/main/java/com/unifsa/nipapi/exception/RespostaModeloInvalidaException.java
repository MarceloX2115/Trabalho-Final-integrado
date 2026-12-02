package com.unifsa.nipapi.exception;

public class RespostaModeloInvalidaException extends RuntimeException {

    public RespostaModeloInvalidaException(String mensagem) {
        super(mensagem);
    }

    public RespostaModeloInvalidaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
