package br.com.obra360.application.exception;

public class AcessoNegadoException extends RuntimeException {
    public AcessoNegadoException() { super("Acesso não autorizado."); }
}
