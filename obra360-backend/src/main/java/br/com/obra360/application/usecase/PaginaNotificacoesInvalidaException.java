package br.com.obra360.application.usecase;

public final class PaginaNotificacoesInvalidaException extends RuntimeException {
    public PaginaNotificacoesInvalidaException() {
        super("Página de notificações fora do intervalo permitido.");
    }
}
