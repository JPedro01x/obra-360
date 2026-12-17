package br.com.obra360.application.usecase;

import br.com.obra360.application.model.ProjetoCriado;
import br.com.obra360.application.model.ProjetoNovo;
import br.com.obra360.application.exception.ProjetoInvalidoException;
import br.com.obra360.application.port.out.ProjetoCriacaoPort;
import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.NotificacaoAudiencePort;
import br.com.obra360.application.port.out.NotificacaoWritePort;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CriarProjetoTest {
    @Test
    void createsProjectThroughPortAndEmitsProjectCreatedNotification() {
        ProjetoCriacaoPort repository = mock(ProjetoCriacaoPort.class);
        var created = new ProjetoCriado(21L, 7L, 9L, "Casa A", BigDecimal.TEN,
                BigDecimal.valueOf(100), LocalDate.now(), LocalDate.now().plusDays(40),
                OffsetDateTime.parse("2026-12-10T12:00:00Z"), false);
        when(repository.criar(7L, 42L, normalizedRequest())).thenReturn(created);
        var fixture = notificationFixture();
        var useCase = new CriarProjeto(repository, fixture.notifications());

        ProjetoCriado result = useCase.executar(7L, 42L, request());

        assertSame(created, result);
        verify(repository).criar(7L, 42L, normalizedRequest());
        assertEquals(List.of(8L), fixture.savedUsers());
        assertEquals("projeto:21:criado", fixture.savedEventKeys().getFirst());
    }

    @Test
    void rejectsInvalidTenantAndActorBeforeCallingPersistence() {
        ProjetoCriacaoPort repository = mock(ProjetoCriacaoPort.class);
        var fixture = notificationFixture();
        var useCase = new CriarProjeto(repository, fixture.notifications());

        assertThrows(ProjetoInvalidoException.class, () -> useCase.executar(0L, 42L, request()));
        assertThrows(ProjetoInvalidoException.class, () -> useCase.executar(7L, 0L, request()));
        verifyNoInteractions(repository);
    }

    private static ProjetoNovo request() {
        return new ProjetoNovo(" Casa A ", 9L, BigDecimal.TEN, BigDecimal.valueOf(100),
                LocalDate.now(), LocalDate.now().plusDays(40));
    }

    private static ProjetoNovo normalizedRequest() {
        return new ProjetoNovo("Casa A", 9L, BigDecimal.TEN, BigDecimal.valueOf(100),
                LocalDate.now(), LocalDate.now().plusDays(40));
    }

    private static NotificationFixture notificationFixture() {
        var saved = new java.util.ArrayList<Long>();
        var keys = new java.util.ArrayList<String>();
        CurrentTenantPort tenant = () -> 7L;
        NotificacaoAudiencePort audience = new NotificacaoAudiencePort() {
            @Override public boolean isActiveRecipient(long tenantId, long userId) { return tenantId == 7L; }
            @Override public List<Long> projectRecipients(long tenantId, long projectId, Set<String> profiles) {
                return List.of(42L, 8L);
            }
            @Override public List<Long> companyRecipients(long tenantId, Set<String> profiles) { return List.of(); }
        };
        NotificacaoWritePort write = new NotificacaoWritePort() {
            @Override public void save(long tenantId, long userId, String message, OffsetDateTime createdAt) { saved.add(userId); }
            @Override public boolean saveOnce(long tenantId, long userId, String eventKey, String message, OffsetDateTime createdAt) {
                saved.add(userId); keys.add(eventKey); return true;
            }
        };
        var notifications = new NotificacaoService(tenant, audience, write,
                Clock.fixed(Instant.parse("2026-12-10T12:00:00Z"), ZoneOffset.UTC));
        return new NotificationFixture(notifications, saved, keys);
    }

    private record NotificationFixture(NotificacaoService notifications, List<Long> savedUsers,
                                       List<String> savedEventKeys) { }
}
