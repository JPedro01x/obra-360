package br.com.obra360.application.port.out;

import java.time.OffsetDateTime;

public interface NotificacaoWritePort {
    void save(long tenantId, long userId, String message, OffsetDateTime createdAt);

    boolean saveOnce(long tenantId, long userId, String eventKey, String message, OffsetDateTime createdAt);
}
