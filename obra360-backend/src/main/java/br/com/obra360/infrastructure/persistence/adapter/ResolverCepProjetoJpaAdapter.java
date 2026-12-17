package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.ResolverCepProjetoPort;
import br.com.obra360.application.service.LojaMaterialService;
import br.com.obra360.domain.entity.ProjetoObraEntity;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class ResolverCepProjetoJpaAdapter implements ResolverCepProjetoPort {
    private final EntityManager entityManager;
    private final LojaMaterialService cepService;

    public ResolverCepProjetoJpaAdapter(EntityManager entityManager, LojaMaterialService cepService) {
        this.entityManager = entityManager;
        this.cepService = cepService;
    }

    @Override
    @Transactional(readOnly = true)
    public String resolver(long empresaId, long projetoId, String cep) {
        boolean exists = !entityManager.createQuery(
                        "select p.id from ProjetoObraEntity p where p.id=:id and p.empresaId=:tenant", Long.class)
                .setParameter("id", projetoId).setParameter("tenant", empresaId).setMaxResults(1)
                .getResultList().isEmpty();
        if (!exists) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Obra não encontrada nesta empresa.");
        return cepService.resolverCep(cep);
    }
}
