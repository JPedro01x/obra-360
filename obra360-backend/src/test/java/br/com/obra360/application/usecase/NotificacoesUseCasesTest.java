package br.com.obra360.application.usecase;

import br.com.obra360.application.model.NotificacaoResumo;
import br.com.obra360.application.model.PaginaNotificacoes;
import br.com.obra360.application.port.out.NotificacoesPort;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class NotificacoesUseCasesTest {
    @Test
    void listsOnlyTheRequestedTenantAndUserPageWithCounts() {
        var item = new NotificacaoResumo(7L, 11L, 22L, "Projeto criado", "project.created",
                OffsetDateTime.parse("2026-12-10T12:00:00Z"), null);
        NotificacoesPort port = new FakePort(List.of(item), 1, 4);

        var page = new ListarNotificacoes(port).execute(11L, 22L, 0);

        assertEquals(List.of(item), page.items());
        assertEquals(1, page.naoLidas());
        assertEquals(4, page.total());
    }

    @Test
    void rejectsPageOutsideSupportedRangeBeforeCallingPort() {
        var port = new FakePort(List.of(), 0, 0);
        var useCase = new ListarNotificacoes(port);

        assertThrows(PaginaNotificacoesInvalidaException.class,
                () -> useCase.execute(11L, 22L, -1));
        assertThrows(PaginaNotificacoesInvalidaException.class,
                () -> useCase.execute(11L, 22L, 100001));
        assertEquals(0, port.calls);
    }

    @Test
    void marksNotificationReadAtInjectedTime() {
        var readAt = new AtomicReference<OffsetDateTime>();
        NotificacoesPort port = new FakePort(List.of(), 0, 0) {
            @Override public boolean marcarComoLida(long notificationId, long tenantId, long userId,
                                                     OffsetDateTime timestamp) {
                readAt.set(timestamp);
                return true;
            }
        };
        Clock clock = Clock.fixed(Instant.parse("2026-12-10T15:00:00Z"), ZoneOffset.UTC);

        new MarcarNotificacaoComoLida(port, clock).execute(7L, 11L, 22L);

        assertEquals(OffsetDateTime.parse("2026-12-10T15:00:00Z"), readAt.get());
    }

    @Test
    void reportsMissingOrForeignNotificationWithoutRevealingItsExistence() {
        NotificacoesPort port = new FakePort(List.of(), 0, 0) {
            @Override public boolean marcarComoLida(long notificationId, long tenantId, long userId,
                                                     OffsetDateTime timestamp) {
                return false;
            }
        };

        assertThrows(NotificacaoNaoEncontradaException.class,
                () -> new MarcarNotificacaoComoLida(port, Clock.systemUTC()).execute(7L, 11L, 22L));
    }

    private static class FakePort implements NotificacoesPort {
        private final List<NotificacaoResumo> items;
        private final long unread;
        private final long total;
        private int calls;

        private FakePort(List<NotificacaoResumo> items, long unread, long total) {
            this.items = items;
            this.unread = unread;
            this.total = total;
        }

        @Override public PaginaNotificacoes listar(long tenantId, long userId, int page, int pageSize) {
            calls++;
            return new PaginaNotificacoes(items, unread, total);
        }
        @Override public boolean marcarComoLida(long notificationId, long tenantId, long userId,
                                                 OffsetDateTime timestamp) { return true; }
    }
}
