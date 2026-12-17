package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.ConviteResumo;
import br.com.obra360.application.port.out.ConvitesReadPort;
import br.com.obra360.domain.entity.ConviteEntity;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public class ConvitesJpaReadAdapter implements ConvitesReadPort {
    private final EntityManager entityManager;
    public ConvitesJpaReadAdapter(EntityManager entityManager) { this.entityManager = entityManager; }

    @Override @Transactional(readOnly = true)
    public List<ConviteResumo> listar(long empresaId) {
        return entityManager.createQuery("select c from ConviteEntity c where c.empresaId=:empresa order by c.criadoEm desc", ConviteEntity.class)
            .setParameter("empresa", empresaId).setMaxResults(100).getResultList().stream()
            .map(c -> new ConviteResumo(c.getId(), c.getEmail(), c.getPerfil(), c.getExpiraEm(), c.isUsado(), c.isRevogado()))
            .toList();
    }
}
