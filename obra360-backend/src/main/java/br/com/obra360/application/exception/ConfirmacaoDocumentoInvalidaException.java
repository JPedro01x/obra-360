package br.com.obra360.application.exception;

public class ConfirmacaoDocumentoInvalidaException extends IllegalArgumentException {
    public ConfirmacaoDocumentoInvalidaException() {
        super("Confirme o título do documento.");
    }
}
