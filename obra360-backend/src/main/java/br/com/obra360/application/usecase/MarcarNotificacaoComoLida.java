package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.NotificacoesPort;
import java.time.Clock;
import java.time.OffsetDateTime;

public final class MarcarNotificacaoComoLida {
    private final NotificacoesPort notificacoes;
    private final Clock clock;

    public MarcarNotificacaoComoLida(NotificacoesPort notificacoes, Clock clock) {
        this.notificacoes = notificacoes;
        this.clock = clock;
    }

    public void execute(long notificationId, long tenantId, long userId) {
        if (notificationId <= 0 || tenantId <= 0 || userId <= 0
                || !notificacoes.marcarComoLida(notificationId, tenantId, userId,
                OffsetDateTime.now(clock))) {
            throw new NotificacaoNaoEncontradaException();
        }
    }
}
