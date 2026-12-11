package br.com.obra360.application.exception;

public class DocumentoUploadInvalidoException extends IllegalArgumentException {
    public DocumentoUploadInvalidoException(String message) {
        super(message);
    }
}
