package br.com.obra360.application.exception;

public class AtendimentoNaoEncontradoException extends RuntimeException {
    public AtendimentoNaoEncontradoException() { super("Solicitação não encontrada nesta empresa."); }
}
