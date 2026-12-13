package br.com.obra360.application.exception;

public class PreparacaoTrabalhistaException extends RuntimeException {
    public enum Codigo { INVALIDO, NAO_ENCONTRADA, CONFLITO, LIMITE_EXCEDIDO }
    private final Codigo codigo;

    public PreparacaoTrabalhistaException(Codigo codigo, String mensagem) {
        super(mensagem);
        this.codigo = codigo;
    }

    public Codigo codigo() { return codigo; }
}
