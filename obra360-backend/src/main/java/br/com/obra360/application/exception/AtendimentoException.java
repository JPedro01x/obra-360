package br.com.obra360.application.exception;

public final class AtendimentoException extends RuntimeException {
    private final Codigo codigo;

    public AtendimentoException(Codigo codigo, String mensagem) {
        super(mensagem);
        this.codigo = codigo;
    }

    public Codigo codigo() { return codigo; }

    public enum Codigo { INVALIDO, NAO_ENCONTRADO, CONFLITO }
}
