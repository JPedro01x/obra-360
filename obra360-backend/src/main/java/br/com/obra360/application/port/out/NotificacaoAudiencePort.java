package br.com.obra360.application.port.out;

import java.util.List;
import java.util.Set;

public interface NotificacaoAudiencePort {
    boolean isActiveRecipient(long tenantId, long userId);

    List<Long> projectRecipients(long tenantId, long projectId, Set<String> profiles);

    List<Long> companyRecipients(long tenantId, Set<String> profiles);
}
