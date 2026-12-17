package br.com.obra360.infrastructure.persistence.audit;

import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.repository.LogAuditoriaRepository;
import com.mongodb.MongoException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AuditSynchronizationJob {
    private static final Logger LOGGER = LoggerFactory.getLogger(AuditSynchronizationJob.class);
    private final LogAuditoriaRepository repository;
    private final AuditMongoStore store;
    private boolean syncFailed;

    public AuditSynchronizationJob(LogAuditoriaRepository repository, AuditMongoStore store) {
        this.repository = repository;
        this.store = store;
    }

    @Scheduled(fixedDelayString = "${obra360.audit.poll-ms:3000}")
    public void synchronize() {
        if (store.collection() == null) return;
        try {
            var batch = repository.findByProjetadoMongodbFalseAndEmpresaIdIsNotNullOrderById(PageRequest.of(0, 250));
            if (store.sincronizar(batch) && !batch.isEmpty())
                repository.marcarProjetados(batch.stream().map(LogAuditoriaEntity::getId).toList());
            if (syncFailed) LOGGER.info("Sincronização de auditoria com MongoDB retomada.");
            syncFailed = false;
        } catch (MongoException ex) {
            if (!syncFailed) LOGGER.warn("Sincronização de auditoria com MongoDB indisponível. Novas tentativas serão feitas.");
            syncFailed = true;
        }
    }
}
