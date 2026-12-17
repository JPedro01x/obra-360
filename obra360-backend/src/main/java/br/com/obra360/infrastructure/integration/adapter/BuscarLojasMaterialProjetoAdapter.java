package br.com.obra360.infrastructure.integration.adapter;

import br.com.obra360.application.model.LojaMaterialProjeto;
import br.com.obra360.application.port.out.BuscarLojasMaterialProjetoPort;
import br.com.obra360.application.service.LojaMaterialService;
import br.com.obra360.domain.entity.MaterialPlanejadoObraEntity;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;

@Component
public class BuscarLojasMaterialProjetoAdapter implements BuscarLojasMaterialProjetoPort {
    private final EntityManager entityManager;
    private final LojaMaterialService lojas;

    public BuscarLojasMaterialProjetoAdapter(EntityManager entityManager, LojaMaterialService lojas) {
        this.entityManager = entityManager;
        this.lojas = lojas;
    }

    @Override
    @Transactional(readOnly = true)
    public List<LojaMaterialProjeto> buscar(long empresaId, long projetoId, long materialId, String localidade)
            throws IOException, InterruptedException {
        boolean projectExists = !entityManager.createQuery(
                        "select p.id from ProjetoObraEntity p where p.id=:id and p.empresaId=:tenant", Long.class)
                .setParameter("id", projetoId).setParameter("tenant", empresaId).setMaxResults(1)
                .getResultList().isEmpty();
        if (!projectExists) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Obra não encontrada nesta empresa.");

        var material = entityManager.createQuery("select m from MaterialPlanejadoObraEntity m " +
                        "where m.id=:material and m.projetoObraId=:project", MaterialPlanejadoObraEntity.class)
                .setParameter("material", materialId).setParameter("project", projetoId).setMaxResults(1)
                .getResultList().stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return lojas.buscar(material.getNome(), localidade).stream()
                .map(store -> new LojaMaterialProjeto(store.nome(), store.endereco(), store.mapa())).toList();
    }
}
