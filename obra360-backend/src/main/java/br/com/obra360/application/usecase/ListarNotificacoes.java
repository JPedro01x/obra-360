package br.com.obra360.application.usecase;

import br.com.obra360.application.model.PaginaNotificacoes;
import br.com.obra360.application.port.out.NotificacoesPort;

public final class ListarNotificacoes {
    private static final int PAGE_SIZE = 25;
    private static final int MAX_PAGE = 100_000;

    private final NotificacoesPort notificacoes;

    public ListarNotificacoes(NotificacoesPort notificacoes) {
        this.notificacoes = notificacoes;
    }

    public PaginaNotificacoes execute(long tenantId, long userId, int page) {
        if (tenantId <= 0 || userId <= 0 || page < 0 || page > MAX_PAGE) {
            throw new PaginaNotificacoesInvalidaException();
        }
        return notificacoes.listar(tenantId, userId, page, PAGE_SIZE);
    }
}
