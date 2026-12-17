package br.com.obra360.infrastructure.persistence.readmodel;

import br.com.obra360.application.model.WorkspaceEngineerOption;
import br.com.obra360.application.port.out.WorkspaceEngineersReadPort;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Repository
public class WorkspaceEngineersJpaAdapter implements WorkspaceEngineersReadPort {
    private final EntityManager entityManager;

    public WorkspaceEngineersJpaAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkspaceEngineerOption> listar(long empresaId) {
        return entityManager.createQuery("select new br.com.obra360.application.model.WorkspaceEngineerOption(u.id, u.nome) " +
                "from UsuarioEntity u where u.empresaId = :tenant and u.ativo = true " +
                "and u.perfil in ('ENGENHEIRO','GERENTE_OBRA') order by u.nome", WorkspaceEngineerOption.class)
            .setParameter("tenant", empresaId).getResultList();
    }
}
