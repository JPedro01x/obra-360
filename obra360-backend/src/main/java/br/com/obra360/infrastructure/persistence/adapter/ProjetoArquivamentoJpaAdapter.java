package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.ProjetoParaArquivamento;
import br.com.obra360.application.port.out.ProjetoArquivamentoPort;
import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.entity.ProjetoObraEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Repository
public class ProjetoArquivamentoJpaAdapter implements ProjetoArquivamentoPort {
    private final EntityManager entityManager;

    public ProjetoArquivamentoJpaAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public ProjetoParaArquivamento buscar(long empresaId, long projetoId) {
        List<ProjetoObraEntity> rows = entityManager.createQuery(
                        "select p from ProjetoObraEntity p where p.id=:id and p.empresaId=:tenant",
                        ProjetoObraEntity.class)
                .setParameter("id", projetoId).setParameter("tenant", empresaId)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList();
        ProjetoObraEntity project = rows.stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return new ProjetoParaArquivamento(project.getId(), project.getNome(), project.isArquivado());
    }

    @Override
    @Transactional
    public void arquivar(long empresaId, long projetoId, long usuarioAutorId) {
        ProjetoObraEntity project = entityManager.find(ProjetoObraEntity.class, projetoId, LockModeType.PESSIMISTIC_WRITE);
        if (project == null || !Long.valueOf(empresaId).equals(project.getEmpresaId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (project.isArquivado()) return;
        project.setArquivado(true);
        entityManager.persist(LogAuditoriaEntity.builder().empresaId(empresaId).usuarioId(usuarioAutorId)
                .acao("ARQUIVAR_PROJETO").entidadeAfetada("projeto_obra").entidadeId(projetoId).build());
    }

    @Override
    @Transactional
    public void restaurar(long empresaId, long projetoId, long usuarioAutorId) {
        ProjetoObraEntity project = entityManager.createQuery(
                        "select p from ProjetoObraEntity p where p.id=:id and p.empresaId=:tenant and p.arquivado=true",
                        ProjetoObraEntity.class)
                .setParameter("id", projetoId).setParameter("tenant", empresaId)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList().stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        project.setArquivado(false);
        entityManager.persist(LogAuditoriaEntity.builder().empresaId(empresaId).usuarioId(usuarioAutorId)
                .acao("RESTAURAR_ARQUIVADO").entidadeAfetada("projetos").entidadeId(projetoId).build());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjetoParaArquivamento> listarArquivados(long empresaId, int pagina) {
        return entityManager.createQuery(
                        "select p.id, p.nome from ProjetoObraEntity p " +
                                "where p.arquivado=true and p.empresaId=:tenant order by p.id desc",
                        Object[].class)
                .setParameter("tenant", empresaId)
                .setFirstResult(pagina * 25)
                .setMaxResults(26)
                .getResultList().stream()
                .map(row -> new ProjetoParaArquivamento((Long) row[0], (String) row[1], true))
                .toList();
    }
}
