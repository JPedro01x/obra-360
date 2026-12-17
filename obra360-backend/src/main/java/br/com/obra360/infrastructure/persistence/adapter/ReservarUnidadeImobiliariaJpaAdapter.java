package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.ReservarUnidadeImobiliariaPort;
import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.entity.UnidadeImobiliariaEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import br.com.obra360.domain.security.PerfisConta;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class ReservarUnidadeImobiliariaJpaAdapter implements ReservarUnidadeImobiliariaPort {
    private final EntityManager entityManager;

    public ReservarUnidadeImobiliariaJpaAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public void reservar(long empresaId, long corretorId, long unidadeId) {
        var broker = entityManager.find(UsuarioEntity.class, corretorId);
        if (broker == null || !Long.valueOf(empresaId).equals(broker.getEmpresaId())
                || !Boolean.TRUE.equals(broker.getAtivo()) || !PerfisConta.externo(broker.getPerfil())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        boolean hasProjectAccess = entityManager.createQuery(
                        "select count(a) from AcessoExternoEntity a where a.usuarioId=:user and a.empresaId=:tenant and a.perfil=:profile",
                        Long.class)
                .setParameter("user", corretorId).setParameter("tenant", empresaId)
                .setParameter("profile", broker.getPerfil()).getSingleResult() > 0;
        if (!hasProjectAccess) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro não vinculado à sua conta.");

        var unit = entityManager.find(UnidadeImobiliariaEntity.class, unidadeId, LockModeType.PESSIMISTIC_WRITE);
        if (unit == null || entityManager.createQuery(
                        "select count(p) from ProjetoObraEntity p where p.id=:project and p.empresaId=:tenant", Long.class)
                        .setParameter("project", unit.getProjetoObraId()).setParameter("tenant", empresaId).getSingleResult() == 0
                || entityManager.createQuery(
                        "select count(a) from AcessoExternoEntity a where a.usuarioId=:user and a.empresaId=:tenant " +
                                "and a.perfil=:profile and a.projetoObraId=:project", Long.class)
                        .setParameter("user", corretorId).setParameter("tenant", empresaId)
                        .setParameter("profile", broker.getPerfil()).setParameter("project", unit.getProjetoObraId())
                        .getSingleResult() == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro não vinculado à sua conta.");
        }
        if (!"DISPONIVEL".equals(unit.getStatusVenda())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Unidade não está mais disponível.");
        }
        unit.setStatusVenda("RESERVADO");
        unit.setReservaUsuarioId(broker.getId());
        entityManager.persist(LogAuditoriaEntity.builder().empresaId(empresaId).usuarioId(broker.getId())
                .acao("RESERVAR_UNIDADE").entidadeAfetada("unidade_imobiliaria").entidadeId(unidadeId).build());
    }
}
