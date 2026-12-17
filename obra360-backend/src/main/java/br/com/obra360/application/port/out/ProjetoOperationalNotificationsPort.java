package br.com.obra360.application.port.out;

import java.util.Set;

public interface ProjetoOperationalNotificationsPort {
    void notifyProject(Long projectId, Long actor, String eventKey, String message, Set<String> profiles);
    void sendOnce(Long recipient, String eventKey, String message);
}
