package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.DocumentoProjeto;
import br.com.obra360.application.port.out.DocumentosProjetoPort;
import br.com.obra360.domain.entity.DocumentoProjetoEntity;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Repository
public class DocumentosProjetoJpaAdapter implements DocumentosProjetoPort {
    private final EntityManager entityManager;
    public DocumentosProjetoJpaAdapter(EntityManager entityManager) { this.entityManager = entityManager; }

    @Override @Transactional(readOnly = true)
    public List<DocumentoProjeto> listarTodos() {
        return entityManager.createQuery("select d from DocumentoProjetoEntity d", DocumentoProjetoEntity.class)
            .getResultList().stream().map(DocumentosProjetoJpaAdapter::toModel).toList();
    }

    @Override @Transactional(readOnly = true)
    public List<DocumentoProjeto> listarPorProjeto(long projetoId) {
        return entityManager.createQuery("select d from DocumentoProjetoEntity d where d.projetoObraId = :projetoId", DocumentoProjetoEntity.class)
            .setParameter("projetoId", projetoId).getResultList().stream().map(DocumentosProjetoJpaAdapter::toModel).toList();
    }

    @Override @Transactional
    public DocumentoProjeto salvar(DocumentoProjeto documento) {
        DocumentoProjetoEntity entity = toEntity(documento);
        if (entity.getId() == null) { entityManager.persist(entity); entityManager.flush(); }
        else { entity = entityManager.merge(entity); entityManager.flush(); }
        return toModel(entity);
    }

    private static DocumentoProjeto toModel(DocumentoProjetoEntity entity) {
        return new DocumentoProjeto(entity.getId(), entity.getProjetoObraId(), entity.getTitulo(), entity.getTipoDocumento(),
            entity.getNomeArquivo(), entity.getUrlArmazenamento(), entity.getHashArquivoSha256(), entity.getVersao(),
            entity.getDataCriacao(), entity.isArquivado());
    }

    private static DocumentoProjetoEntity toEntity(DocumentoProjeto model) {
        return DocumentoProjetoEntity.builder().id(model.id()).projetoObraId(model.projetoObraId()).titulo(model.titulo())
            .tipoDocumento(model.tipoDocumento()).nomeArquivo(model.nomeArquivo()).urlArmazenamento(model.urlArmazenamento())
            .hashArquivoSha256(model.hashArquivoSha256()).versao(model.versao()).dataCriacao(model.dataCriacao())
            .arquivado(model.arquivado()).build();
    }
}
