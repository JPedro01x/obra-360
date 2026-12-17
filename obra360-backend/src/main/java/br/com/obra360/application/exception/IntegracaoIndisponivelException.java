package br.com.obra360.application.exception;

public class IntegracaoIndisponivelException extends RuntimeException {
    public IntegracaoIndisponivelException(String integracao) {
        super(integracao + " não configurado nesta instalação.");
    }
}
