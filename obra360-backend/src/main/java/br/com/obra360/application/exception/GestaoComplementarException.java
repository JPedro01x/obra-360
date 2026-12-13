package br.com.obra360.application.exception;

public class GestaoComplementarException extends RuntimeException {
    public enum Codigo { NAO_ENCONTRADO, CONFLITO, INVALIDO }
    private final Codigo codigo;
    public GestaoComplementarException(Codigo codigo, String mensagem) { super(mensagem); this.codigo = codigo; }
    public Codigo codigo() { return codigo; }
}
