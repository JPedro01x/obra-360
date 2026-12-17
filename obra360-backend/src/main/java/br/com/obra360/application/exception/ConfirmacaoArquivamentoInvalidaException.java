package br.com.obra360.application.exception;

public final class ConfirmacaoArquivamentoInvalidaException extends RuntimeException {
    public ConfirmacaoArquivamentoInvalidaException() {
        super("Digite o nome atual do cadastro para confirmar o arquivamento.");
    }
}
