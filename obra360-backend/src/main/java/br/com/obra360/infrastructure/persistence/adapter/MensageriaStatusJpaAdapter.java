package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.MensageriaMetricas;
import br.com.obra360.application.port.out.MensageriaStatusPort;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.time.OffsetDateTime;

@Repository
public class MensageriaStatusJpaAdapter implements MensageriaStatusPort {
    private final EntityManager entityManager;

    public MensageriaStatusJpaAdapter(EntityManager entityManager) { this.entityManager = entityManager; }

    @Override @Transactional(readOnly = true)
    public MensageriaMetricas consultar(long empresaId, OffsetDateTime corteAtraso) {
        long failures = entityManager.createQuery("select count(f) from FalhaMensageriaEntity f where f.empresaId=:empresa and f.resolvidoEm is null", Long.class)
            .setParameter("empresa", empresaId).getSingleResult();
        long delayed = entityManager.createQuery("select count(e) from EventoMensagemEntity e where e.empresaId=:empresa and e.processadoEm is null and e.criadoEm<:corte", Long.class)
            .setParameter("empresa", empresaId).setParameter("corte", corteAtraso).getSingleResult();
        long pending = countEvents(empresaId, "e.publicadoEm is null and e.processadoEm is null");
        long awaiting = countEvents(empresaId, "e.publicadoEm is not null and e.processadoEm is null");
        long processed = countEvents(empresaId, "e.processadoEm is not null");
        return new MensageriaMetricas(pending, awaiting, processed, failures, delayed);
    }

    private long countEvents(long empresaId, String predicate) {
        return entityManager.createQuery("select count(e) from EventoMensagemEntity e where e.empresaId=:empresa and " + predicate, Long.class)
            .setParameter("empresa", empresaId).getSingleResult();
    }
}
