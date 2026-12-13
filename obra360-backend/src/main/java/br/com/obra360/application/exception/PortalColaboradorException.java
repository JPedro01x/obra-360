package br.com.obra360.application.exception;

public class PortalColaboradorException extends RuntimeException {
    public enum Codigo { INVALIDO, NAO_ENCONTRADO }
    private final Codigo codigo;

    public PortalColaboradorException(Codigo codigo, String mensagem) {
        super(mensagem);
        this.codigo = codigo;
    }

    public Codigo codigo() { return codigo; }
}
