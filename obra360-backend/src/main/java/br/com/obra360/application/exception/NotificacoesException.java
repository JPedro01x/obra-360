package br.com.obra360.application.exception;

public class NotificacoesException extends RuntimeException {
    public enum Codigo { INVALIDA, NAO_ENCONTRADA }
    private final Codigo codigo;

    public NotificacoesException(Codigo codigo, String mensagem) {
        super(mensagem);
        this.codigo = codigo;
    }

    public Codigo codigo() { return codigo; }
}
