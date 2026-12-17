package br.com.obra360.application.exception;

/** Erro de entrada de um caso de uso, independente do protocolo de transporte. */
public class EntradaInvalidaException extends RuntimeException {
    public EntradaInvalidaException(String message) {
        super(message);
    }
}
