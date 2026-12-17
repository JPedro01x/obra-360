package br.com.obra360.application.exception;

/** Indicates that a project command does not satisfy application rules. */
public final class ProjetoInvalidoException extends RuntimeException {
    public ProjetoInvalidoException(String message) {
        super(message);
    }
}
