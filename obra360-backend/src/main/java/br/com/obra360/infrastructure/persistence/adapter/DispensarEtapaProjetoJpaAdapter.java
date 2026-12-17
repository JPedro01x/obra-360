package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.DispensarEtapaProjetoPort;
import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.entity.ProjetoConfiguracaoEtapaEntity;
import br.com.obra360.domain.entity.ProjetoObraEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class DispensarEtapaProjetoJpaAdapter implements DispensarEtapaProjetoPort {
    private final EntityManager entityManager;

    public DispensarEtapaProjetoJpaAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public void dispensar(long empresaId, long projetoId, String etapa, String justificativa, long usuarioId) {
        entityManager.createQuery("select p from ProjetoObraEntity p where p.id=:id and p.empresaId=:tenant", ProjetoObraEntity.class)
            .setParameter("id", projetoId).setParameter("tenant", empresaId)
            .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList().stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Obra não encontrada nesta empresa."));

        var rows = entityManager.createQuery("select e from ProjetoConfiguracaoEtapaEntity e " +
                        "where e.empresaId=:tenant and e.projetoObraId=:project and e.etapa=:step",
                        ProjetoConfiguracaoEtapaEntity.class)
            .setParameter("tenant", empresaId).setParameter("project", projetoId).setParameter("step", etapa)
            .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList();
        var waiver = rows.isEmpty() ? new ProjetoConfiguracaoEtapaEntity() : rows.get(0);
        waiver.setEmpresaId(empresaId);
        waiver.setProjetoObraId(projetoId);
        waiver.setEtapa(etapa);
        waiver.setJustificativa(justificativa);
        waiver.setUsuarioId(usuarioId);
        if (rows.isEmpty()) entityManager.persist(waiver);
        entityManager.persist(LogAuditoriaEntity.builder().empresaId(empresaId).usuarioId(usuarioId)
            .acao("DISPENSAR_ETAPA_CONFIGURACAO").entidadeAfetada("projeto_configuracao_etapa").entidadeId(projetoId).build());
    }
}
