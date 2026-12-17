package br.com.obra360.application.exception;

public class CadastroNaoEncontradoException extends RuntimeException {
    public CadastroNaoEncontradoException() { super("Cadastro não encontrado nesta empresa."); }
}
