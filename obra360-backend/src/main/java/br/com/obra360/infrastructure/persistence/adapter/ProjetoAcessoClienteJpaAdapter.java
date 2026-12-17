package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.ProjetoAcessoClientePort;
import br.com.obra360.domain.entity.AcessoExternoEntity;
import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.entity.ProjetoObraEntity;
import br.com.obra360.domain.entity.UnidadeImobiliariaEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class ProjetoAcessoClienteJpaAdapter implements ProjetoAcessoClientePort {
    private final EntityManager entityManager;

    public ProjetoAcessoClienteJpaAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public void atualizarUnidade(long empresaId, long projetoId, long acessoId, long unidadeId, long usuarioAutorId) {
        var project = entityManager.createQuery(
                        "select p from ProjetoObraEntity p where p.id=:id and p.empresaId=:tenant",
                        ProjetoObraEntity.class)
                .setParameter("id", projetoId).setParameter("tenant", empresaId)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList().stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Obra não encontrada nesta empresa."));
        var access = entityManager.find(AcessoExternoEntity.class, acessoId, LockModeType.PESSIMISTIC_WRITE);
        if (access == null || !Long.valueOf(empresaId).equals(access.getEmpresaId())
                || !Long.valueOf(projetoId).equals(access.getProjetoObraId()) || !"CLIENTE".equals(access.getPerfil())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        var unit = entityManager.find(UnidadeImobiliariaEntity.class, unidadeId);
        if (unit == null || !Long.valueOf(projetoId).equals(unit.getProjetoObraId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecione uma unidade desta obra.");
        }
        long duplicates = entityManager.createQuery(
                        "select count(a) from AcessoExternoEntity a where a.empresaId=:tenant " +
                                "and a.projetoObraId=:project and a.usuarioId=:user and a.perfil='CLIENTE' " +
                                "and a.unidadeImobiliariaId=:unit and a.id<>:id", Long.class)
                .setParameter("tenant", empresaId).setParameter("project", projetoId)
                .setParameter("user", access.getUsuarioId()).setParameter("unit", unit.getId())
                .setParameter("id", acessoId).getSingleResult();
        if (duplicates > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este cliente já tem acesso a essa unidade.");
        }
        access.setUnidadeImobiliariaId(unit.getId());
        entityManager.persist(LogAuditoriaEntity.builder().empresaId(empresaId).usuarioId(usuarioAutorId)
                .acao("EDITAR_ACESSO_CLIENTE").entidadeAfetada("acesso_externo").entidadeId(acessoId).build());
    }
}
