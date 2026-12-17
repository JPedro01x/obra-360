package br.com.obra360.application.exception;

public class IntegridadeDocumentoDivergenteException extends RuntimeException {
    public IntegridadeDocumentoDivergenteException() {
        super("Integridade do documento divergente. Solicite a revisão do arquivo.");
    }
}
