package br.com.obra360.application.exception;

public class SessoesAcessoException extends RuntimeException {
    public enum Codigo { NAO_ENCONTRADA }
    private final Codigo codigo;

    public SessoesAcessoException(Codigo codigo, String mensagem) {
        super(mensagem);
        this.codigo = codigo;
    }

    public Codigo codigo() { return codigo; }
}
