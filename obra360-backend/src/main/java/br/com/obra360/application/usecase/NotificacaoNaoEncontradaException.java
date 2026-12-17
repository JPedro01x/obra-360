package br.com.obra360.application.usecase;

public final class NotificacaoNaoEncontradaException extends RuntimeException {
    public NotificacaoNaoEncontradaException() {
        super("Notificação não encontrada.");
    }
}
