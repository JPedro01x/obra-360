package br.com.obra360.application.exception;

public class DocumentoArquivoIndisponivelException extends RuntimeException {
    public DocumentoArquivoIndisponivelException() {
        super("Arquivo indisponível.");
    }
}
