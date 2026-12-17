package br.com.obra360.application.exception;

public class EmpresaWorkspaceNaoEncontradaException extends RuntimeException {
    public EmpresaWorkspaceNaoEncontradaException() {
        super("Empresa do usuário não encontrada.");
    }
}
