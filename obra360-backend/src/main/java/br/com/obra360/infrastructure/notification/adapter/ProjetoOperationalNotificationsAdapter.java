package br.com.obra360.infrastructure.notification.adapter;

import br.com.obra360.application.port.out.ProjetoOperationalNotificationsPort;
import br.com.obra360.application.usecase.NotificacaoService;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Transitional bridge to the current notification application service. */
@Component
public class ProjetoOperationalNotificationsAdapter implements ProjetoOperationalNotificationsPort {
    private final NotificacaoService notifications;

    public ProjetoOperationalNotificationsAdapter(NotificacaoService notifications) {
        this.notifications = notifications;
    }

    @Override
    public void notifyProject(Long projectId, Long actor, String eventKey, String message, Set<String> profiles) {
        notifications.notifyProject(projectId, actor, eventKey, message, profiles);
    }

    @Override
    public void sendOnce(Long recipient, String eventKey, String message) {
        notifications.sendOnce(recipient, eventKey, message);
    }
}
