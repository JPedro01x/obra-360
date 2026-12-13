package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.MensageriaStatusPort;
import jakarta.persistence.EntityManager;
import java.time.OffsetDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class MensageriaStatusJpaAdapter implements MensageriaStatusPort {
    private final EntityManager em;

    @Override
    @Transactional(readOnly = true)
    public Contagens consultar(Long empresaId) {
        long unpublished = count("e.publicadoEm is null and e.processadoEm is null", empresaId);
        long awaiting = count("e.publicadoEm is not null and e.processadoEm is null", empresaId);
        long processed = count("e.processadoEm is not null", empresaId);
        long failed = em.createQuery("select count(f) from FalhaMensageriaEntity f where f.empresaId=:empresa and f.resolvidoEm is null", Long.class)
                .setParameter("empresa", empresaId).getSingleResult();
        long delayed = em.createQuery("select count(e) from EventoMensagemEntity e where e.empresaId=:empresa and e.processadoEm is null and e.criadoEm<:cut", Long.class)
                .setParameter("empresa", empresaId).setParameter("cut", OffsetDateTime.now().minusMinutes(5)).getSingleResult();
        return new Contagens(unpublished, awaiting, processed, failed, delayed);
    }

    private long count(String condition, Long empresaId) {
        return em.createQuery("select count(e) from EventoMensagemEntity e where e.empresaId=:empresa and " + condition, Long.class)
                .setParameter("empresa", empresaId).getSingleResult();
    }
}
