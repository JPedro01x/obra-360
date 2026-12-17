package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.NotificacaoAudiencePort;
import br.com.obra360.application.port.out.NotificacaoWritePort;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class NotificacaoPublisherUseCaseTest {
    @Test
    void directNotificationRequiresActiveRecipientInCurrentTenantAndBoundsMessage() {
        var fixture = new Fixture();
        fixture.audience.activeUsers = Set.of(41L);
        var service = fixture.service();

        service.send(41L, "x".repeat(520));
        service.send(42L, "cross tenant");

        assertEquals(1, fixture.write.saved.size());
        assertEquals(41L, fixture.write.saved.getFirst().userId());
        assertEquals(500, fixture.write.saved.getFirst().message().length());
    }

    @Test
    void idempotentNotificationBoundsEventKeyAndUsesInjectedClock() {
        var fixture = new Fixture();
        fixture.audience.activeUsers = Set.of(41L);

        fixture.service().sendOnce(41L, "e".repeat(200), "Evento publicado");

        var saved = fixture.write.saved.getFirst();
        assertEquals(180, saved.eventKey().length());
        assertEquals(OffsetDateTime.parse("2026-12-10T15:00:00Z"), saved.createdAt());
        assertTrue(saved.idempotent());
    }

    @Test
    void asynchronousSendUsesTenantFromPersistedEventWithoutRequestContext() {
        var fixture = new Fixture();
        fixture.audience.activeUsers = Set.of(41L);
        fixture.audience.expectedTenant = 17L;

        fixture.service().sendOnce(17L, 41L, "order:9:assigned", "Nova ordem");

        var saved = fixture.write.saved.getFirst();
        assertEquals(17L, saved.tenantId());
        assertEquals(41L, saved.userId());
        assertEquals("order:9:assigned", saved.eventKey());
    }

    @Test
    void projectNotificationsDedupeRecipientsAndNeverNotifyActor() {
        var fixture = new Fixture();
        fixture.audience.activeUsers = Set.of(41L, 42L);
        fixture.audience.projectRecipients = List.of(41L, 41L, 42L, 43L);

        fixture.service().notifyProject(7L, 99L, "project:99:assigned", "Obra atualizada",
                Set.of("GERENTE_OBRA"));

        assertEquals(List.of(41L, 42L), fixture.write.saved.stream().map(Saved::userId).toList());
        assertEquals(2, fixture.write.saved.size());
        assertTrue(fixture.write.saved.stream().allMatch(Saved::idempotent));
    }

    private record Saved(long tenantId, long userId, String message, String eventKey,
                         OffsetDateTime createdAt, boolean idempotent) { }

    private static final class Fixture {
        private final FakeAudience audience = new FakeAudience();
        private final FakeWrite write = new FakeWrite();
        private final CurrentTenantPort tenant = () -> 7L;
        private NotificacaoService service() {
            return new NotificacaoService(tenant, audience, write,
                    Clock.fixed(Instant.parse("2026-12-10T15:00:00Z"), ZoneOffset.UTC));
        }
    }

    private static final class FakeAudience implements NotificacaoAudiencePort {
        private Set<Long> activeUsers = Set.of();
        private List<Long> projectRecipients = List.of();
        private long expectedTenant = 7L;
        @Override public boolean isActiveRecipient(long tenantId, long userId) {
            return tenantId == expectedTenant && activeUsers.contains(userId);
        }
        @Override public List<Long> projectRecipients(long tenantId, long projectId, Set<String> profiles) {
            return projectRecipients;
        }
        @Override public List<Long> companyRecipients(long tenantId, Set<String> profiles) {
            return List.of();
        }
    }

    private static final class FakeWrite implements NotificacaoWritePort {
        private final List<Saved> saved = new ArrayList<>();
        @Override public void save(long tenantId, long userId, String message, OffsetDateTime createdAt) {
            saved.add(new Saved(tenantId, userId, message, null, createdAt, false));
        }
        @Override public boolean saveOnce(long tenantId, long userId, String eventKey, String message,
                                          OffsetDateTime createdAt) {
            saved.add(new Saved(tenantId, userId, message, eventKey, createdAt, true));
            return true;
        }
    }
}
