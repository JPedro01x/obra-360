package br.com.obra360.application.exception;

public final class ArquivadosException extends RuntimeException {
    private final Codigo codigo;
    public ArquivadosException(Codigo codigo, String message) { super(message); this.codigo = codigo; }
    public Codigo codigo() { return codigo; }
    public enum Codigo { NAO_ENCONTRADO, INVALIDO, CONFLITO }
}
