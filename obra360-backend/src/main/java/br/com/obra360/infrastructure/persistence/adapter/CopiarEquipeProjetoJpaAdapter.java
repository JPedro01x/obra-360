package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.CopiarEquipeProjetoPort;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.domain.entity.EquipeTrabalhoEntity;
import br.com.obra360.domain.entity.ProjetoObraEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class CopiarEquipeProjetoJpaAdapter implements CopiarEquipeProjetoPort {
    private final EntityManager entityManager;
    private final OperacaoService operations;

    public CopiarEquipeProjetoJpaAdapter(EntityManager entityManager, OperacaoService operations) {
        this.entityManager = entityManager;
        this.operations = operations;
    }

    @Override
    @Transactional
    public void copiar(long empresaId, long projetoDestinoId, long equipeOrigemId, long usuarioAutorId) {
        var target = entityManager.createQuery(
                        "select p from ProjetoObraEntity p where p.id=:id and p.empresaId=:tenant",
                        ProjetoObraEntity.class)
                .setParameter("id", projetoDestinoId).setParameter("tenant", empresaId)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList().stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Obra não encontrada nesta empresa."));
        var sourceTeam = entityManager.createQuery(
                        "select e from EquipeTrabalhoEntity e join ProjetoObraEntity p on p.id=e.projetoObraId " +
                                "where e.id=:id and p.empresaId=:tenant and p.id<>:project " +
                                "and p.arquivado=false and e.arquivado=false",
                        EquipeTrabalhoEntity.class)
                .setParameter("id", equipeOrigemId).setParameter("project", projetoDestinoId)
                .setParameter("tenant", empresaId).getResultList().stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        long duplicate = entityManager.createQuery(
                        "select count(e) from EquipeTrabalhoEntity e where e.projetoObraId=:project " +
                                "and e.arquivado=false and e.nomeEquipe=:name", Long.class)
                .setParameter("project", target.getId()).setParameter("name", sourceTeam.getNomeEquipe())
                .getSingleResult();
        if (duplicate > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe uma equipe com esse nome nesta obra.");
        }
        operations.createTeam(target.getId(), sourceTeam.getLiderEncarregadoId(), sourceTeam.getNomeEquipe(),
                sourceTeam.getEspecialidade(), sourceTeam.getQuantidadeOperarios(), usuarioAutorId);
    }
}
