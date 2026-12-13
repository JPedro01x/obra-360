package br.com.obra360.application.exception;

public class AcessosExternosException extends RuntimeException {
    public enum Codigo { INVALIDO, NAO_ENCONTRADO, CONFLITO, PROIBIDO }
    private final Codigo codigo;
    public AcessosExternosException(Codigo codigo, String mensagem) { super(mensagem); this.codigo = codigo; }
    public Codigo codigo() { return codigo; }
}
