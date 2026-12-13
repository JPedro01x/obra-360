package br.com.obra360.application.exception;

public class PrivacidadeException extends RuntimeException {
    public enum Codigo { INVALIDO, PROIBIDO }
    private final Codigo codigo;

    public PrivacidadeException(Codigo codigo, String mensagem) {
        super(mensagem);
        this.codigo = codigo;
    }

    public Codigo codigo() { return codigo; }
}
