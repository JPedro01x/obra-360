package br.com.obra360.infrastructure.persistence.readmodel;

import br.com.obra360.application.model.WorkspaceSession;
import br.com.obra360.application.port.out.WorkspaceSessionReadPort;
import br.com.obra360.domain.entity.EmpresaEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Repository
public class WorkspaceSessionJpaAdapter implements WorkspaceSessionReadPort {
    private final EntityManager entityManager;

    public WorkspaceSessionJpaAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<WorkspaceSession> buscar(long empresaId, long usuarioId) {
        UsuarioEntity user = entityManager.createQuery("select u from UsuarioEntity u where u.id=:user and u.empresaId=:tenant", UsuarioEntity.class)
            .setParameter("user", usuarioId).setParameter("tenant", empresaId).getResultStream().findFirst().orElse(null);
        if (user == null) return Optional.empty();
        EmpresaEntity company = entityManager.find(EmpresaEntity.class, empresaId);
        if (company == null) return Optional.empty();
        var companySummary = new WorkspaceSession.EmpresaResumo(company.getId(), company.getCnpj(), company.getRazaoSocial(),
            company.getNomeFantasia(), company.getAmbienteDados(), company.getDataCriacao());
        return Optional.of(new WorkspaceSession(user.getId(), user.getNome(), user.getEmail(), user.getPerfil(), companySummary,
            user.isExigeTrocaSenha(), user.getGoogleSubject() != null));
    }
}
