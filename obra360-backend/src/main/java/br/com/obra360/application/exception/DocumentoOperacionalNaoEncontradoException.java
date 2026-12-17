package br.com.obra360.application.exception;

public class DocumentoOperacionalNaoEncontradoException extends RuntimeException {
    public DocumentoOperacionalNaoEncontradoException() {
        super("Documento não encontrado.");
    }
}
