package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.DocumentoRhResumo;
import br.com.obra360.application.model.PaginaDocumentosRh;
import br.com.obra360.application.port.out.ListarDocumentosRhPort;
import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.entity.RhDocumentoEntity;
import br.com.obra360.domain.entity.RhFuncionarioEntity;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class ListarDocumentosRhJpaAdapter implements ListarDocumentosRhPort {
    private final EntityManager entityManager;

    public ListarDocumentosRhJpaAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public PaginaDocumentosRh listar(long empresaId, long usuarioAutorId, Long funcionarioId,
                                     int page, int size, boolean incluirArquivados) {
        String where = " from RhDocumentoEntity e where e.empresaId=:tenant"
                + (funcionarioId == null ? "" : " and e.funcionarioId=:employee")
                + (incluirArquivados ? "" : " and e.arquivado=false");
        if (funcionarioId != null) {
            var employee = entityManager.find(RhFuncionarioEntity.class, funcionarioId);
            if (employee == null || !Long.valueOf(empresaId).equals(employee.getEmpresaId())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
        }
        var rows = entityManager.createQuery("select e" + where + " order by e.id desc", RhDocumentoEntity.class);
        var count = entityManager.createQuery("select count(e)" + where, Long.class);
        rows.setParameter("tenant", empresaId);
        count.setParameter("tenant", empresaId);
        if (funcionarioId != null) {
            rows.setParameter("employee", funcionarioId);
            count.setParameter("employee", funcionarioId);
        }
        var items = rows.setFirstResult(page * size).setMaxResults(size).getResultList().stream()
                .map(ListarDocumentosRhJpaAdapter::toModel).toList();
        long total = count.getSingleResult();
        entityManager.persist(LogAuditoriaEntity.builder().empresaId(empresaId).usuarioId(usuarioAutorId)
                .acao("RH_CONSULTAR_DOCUMENTOS").entidadeAfetada("rh_funcionario").entidadeId(funcionarioId).build());
        return new PaginaDocumentosRh(items, total, page, size);
    }

    private static DocumentoRhResumo toModel(RhDocumentoEntity entity) {
        return new DocumentoRhResumo(entity.getId(), entity.getEmpresaId(), entity.getCriadoEm(), entity.getVersao(),
                entity.getFuncionarioId(), entity.getUsuarioId(), entity.getGrupo(), entity.getNumeroVersao(),
                entity.getDocumentoAnteriorId(), entity.getTitulo(), entity.getCategoria(), entity.getNomeArquivo(),
                entity.getTipoArquivo(), entity.getTamanho(), entity.getSha256(), entity.getDataValidade(), entity.getArquivado());
    }
}
