package br.com.obra360.application.exception;

public class ProjetoNaoEncontradoException extends RuntimeException {
    public ProjetoNaoEncontradoException() { super("Projeto não encontrado nesta empresa."); }
}
