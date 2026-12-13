package br.com.obra360.application.exception;

public class ExportacaoEmpresaException extends RuntimeException {
    public enum Codigo { CREDENCIAIS_INVALIDAS, IP_BLOQUEADO }
    private final Codigo codigo;

    public ExportacaoEmpresaException(Codigo codigo, String mensagem) {
        super(mensagem);
        this.codigo = codigo;
    }

    public Codigo codigo() { return codigo; }
}
