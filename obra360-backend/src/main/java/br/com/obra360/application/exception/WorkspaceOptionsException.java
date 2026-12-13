package br.com.obra360.application.exception;

public final class WorkspaceOptionsException extends RuntimeException {
    private final Codigo codigo;

    public WorkspaceOptionsException(Codigo codigo, String message) {
        super(message);
        this.codigo = codigo;
    }

    public Codigo codigo() { return codigo; }

    public enum Codigo { INVALIDO, NAO_ENCONTRADO }
}
