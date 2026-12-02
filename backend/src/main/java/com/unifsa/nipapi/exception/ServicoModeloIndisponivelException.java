package com.unifsa.nipapi.exception;

public class ServicoModeloIndisponivelException extends RuntimeException {

    public ServicoModeloIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
