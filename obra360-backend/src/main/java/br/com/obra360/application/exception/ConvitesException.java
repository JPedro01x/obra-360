package br.com.obra360.application.exception;

public class ConvitesException extends RuntimeException {
    public enum Codigo { INVALIDO, NAO_ENCONTRADO, CONFLITO }
    private final Codigo codigo;
    public ConvitesException(Codigo codigo, String mensagem) { super(mensagem); this.codigo = codigo; }
    public Codigo codigo() { return codigo; }
}
