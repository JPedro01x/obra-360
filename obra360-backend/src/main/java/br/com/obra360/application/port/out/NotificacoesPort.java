package br.com.obra360.application.port.out;

import br.com.obra360.application.model.PaginaNotificacoes;
import java.time.OffsetDateTime;

public interface NotificacoesPort {
    PaginaNotificacoes listar(long tenantId, long userId, int page, int pageSize);

    boolean marcarComoLida(long notificationId, long tenantId, long userId, OffsetDateTime readAt);
}
