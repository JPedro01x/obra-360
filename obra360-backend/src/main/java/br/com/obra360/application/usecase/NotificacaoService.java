package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.NotificacaoAudiencePort;
import br.com.obra360.application.port.out.NotificacaoWritePort;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

public final class NotificacaoService {
    private final CurrentTenantPort currentTenant;
    private final NotificacaoAudiencePort audience;
    private final NotificacaoWritePort notifications;
    private final Clock clock;

    public NotificacaoService(CurrentTenantPort currentTenant, NotificacaoAudiencePort audience,
                              NotificacaoWritePort notifications, Clock clock) {
        this.currentTenant = currentTenant;
        this.audience = audience;
        this.notifications = notifications;
        this.clock = clock;
    }

    public void send(Long recipient, String message) {
        Long tenantId = currentTenant.currentTenantId();
        if (!valid(tenantId, recipient, message) || !audience.isActiveRecipient(tenantId, recipient)) return;
        notifications.save(tenantId, recipient, shortMessage(message), OffsetDateTime.now(clock));
    }

    public void sendOnce(Long recipient, String eventKey, String message) {
        sendOnce(currentTenant.currentTenantId(), recipient, eventKey, message);
    }

    /** Uses the tenant persisted with asynchronous events, outside an HTTP request context. */
    public void sendOnce(long tenantId, Long recipient, String eventKey, String message) {
        if (!valid(tenantId, recipient, message) || eventKey == null || eventKey.isBlank()
                || !audience.isActiveRecipient(tenantId, recipient)) return;
        String key = eventKey.substring(0, Math.min(180, eventKey.length()));
        notifications.saveOnce(tenantId, recipient, key, shortMessage(message), OffsetDateTime.now(clock));
    }

    public void notifyProject(Long projectId, Long actor, String eventKey, String message, Set<String> profiles) {
        Long tenantId = currentTenant.currentTenantId();
        if (tenantId == null || projectId == null || profiles == null || profiles.isEmpty()) return;
        Set<Long> recipients = new LinkedHashSet<>(audience.projectRecipients(tenantId, projectId, profiles));
        for (Long recipient : recipients) {
            if (recipient != null && !recipient.equals(actor)) sendOnce(recipient, eventKey, message);
        }
    }

    public void notifyCompanyProfiles(Long actor, String eventKey, String message, Set<String> profiles) {
        Long tenantId = currentTenant.currentTenantId();
        if (tenantId == null || profiles == null || profiles.isEmpty()) return;
        Set<Long> recipients = new LinkedHashSet<>(audience.companyRecipients(tenantId, profiles));
        for (Long recipient : recipients) {
            if (recipient != null && !recipient.equals(actor)) sendOnce(recipient, eventKey, message);
        }
    }

    private static boolean valid(Long tenantId, Long recipient, String message) {
        return tenantId != null && tenantId > 0 && recipient != null && recipient > 0
                && message != null && !message.isBlank();
    }

    private static String shortMessage(String message) {
        return message.substring(0, Math.min(500, message.length()));
    }
}
