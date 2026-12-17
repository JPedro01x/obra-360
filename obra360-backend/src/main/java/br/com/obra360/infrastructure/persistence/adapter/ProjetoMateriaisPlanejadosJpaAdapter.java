package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.MaterialPlanejadoNovo;
import br.com.obra360.application.port.out.ProjetoMateriaisPlanejadosPort;
import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.entity.MaterialPlanejadoObraEntity;
import br.com.obra360.domain.entity.ProjetoObraEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class ProjetoMateriaisPlanejadosJpaAdapter implements ProjetoMateriaisPlanejadosPort {
    private static final int MAX_PLANNED_MATERIALS = 100;
    private final EntityManager entityManager;

    public ProjetoMateriaisPlanejadosJpaAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public void adicionar(long empresaId, long projetoId, long usuarioAutorId, MaterialPlanejadoNovo material) {
        var project = projectForUpdate(empresaId, projetoId);
        long count = entityManager.createQuery(
                        "select count(m) from MaterialPlanejadoObraEntity m where m.projetoObraId=:project", Long.class)
                .setParameter("project", projetoId).getSingleResult();
        if (count >= MAX_PLANNED_MATERIALS) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A lista já contém 100 materiais.");
        }
        var entity = new MaterialPlanejadoObraEntity(projetoId, material.nome(), material.quantidade(), material.unidade());
        entityManager.persist(entity);
        entityManager.persist(audit(empresaId, usuarioAutorId, "PLANEJAR_MATERIAL", "material_planejado_obra", entity.getId()));
    }

    @Override
    @Transactional
    public void atualizar(long empresaId, long projetoId, long materialId, long usuarioAutorId,
                          MaterialPlanejadoNovo material) {
        ensureProjectExists(empresaId, projetoId);
        var entity = entityManager.find(MaterialPlanejadoObraEntity.class, materialId, LockModeType.PESSIMISTIC_WRITE);
        if (entity == null || !Long.valueOf(projetoId).equals(entity.getProjetoObraId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        entity.atualizar(material.nome(), material.quantidade(), material.unidade());
        entityManager.persist(audit(empresaId, usuarioAutorId, "EDITAR_MATERIAL_PLANEJADO", "material_planejado_obra", materialId));
    }

    private ProjetoObraEntity projectForUpdate(long empresaId, long projetoId) {
        var project = project(empresaId, projetoId, LockModeType.PESSIMISTIC_WRITE);
        if (project == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Obra não encontrada nesta empresa.");
        }
        return project;
    }

    private void ensureProjectExists(long empresaId, long projetoId) {
        if (project(empresaId, projetoId, LockModeType.NONE) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Obra não encontrada nesta empresa.");
        }
    }

    private ProjetoObraEntity project(long empresaId, long projetoId, LockModeType lockMode) {
        var query = entityManager.createQuery(
                        "select p from ProjetoObraEntity p where p.id=:id and p.empresaId=:tenant", ProjetoObraEntity.class)
                .setParameter("id", projetoId).setParameter("tenant", empresaId);
        if (lockMode != LockModeType.NONE) query.setLockMode(lockMode);
        return query.getResultList().stream().findFirst().orElse(null);
    }

    private LogAuditoriaEntity audit(long empresaId, long actor, String action, String entity, long id) {
        return LogAuditoriaEntity.builder().empresaId(empresaId).usuarioId(actor).acao(action)
                .entidadeAfetada(entity).entidadeId(id).build();
    }
}
