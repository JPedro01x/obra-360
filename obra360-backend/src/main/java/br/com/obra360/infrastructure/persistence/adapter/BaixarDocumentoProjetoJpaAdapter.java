package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.exception.DocumentoOperacionalNaoEncontradoException;
import br.com.obra360.application.port.out.BaixarDocumentoProjetoPort;
import br.com.obra360.application.port.out.ArquivoPrivadoPort;
import br.com.obra360.domain.entity.DocumentoProjetoEntity;
import br.com.obra360.domain.entity.ProjetoObraEntity;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.io.IOException;

@Repository
public class BaixarDocumentoProjetoJpaAdapter implements BaixarDocumentoProjetoPort {
    private final EntityManager entityManager;
    private final ArquivoPrivadoPort storage;

    public BaixarDocumentoProjetoJpaAdapter(EntityManager entityManager, ArquivoPrivadoPort storage) {
        this.entityManager = entityManager;
        this.storage = storage;
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentoParaDownload buscar(long empresaId, long documentoId) {
        DocumentoProjetoEntity documento = entityManager.createQuery("""
            select d from DocumentoProjetoEntity d
            where d.id = :documentoId
              and d.projetoObraId in (select p.id from ProjetoObraEntity p where p.empresaId = :empresaId)
            """, DocumentoProjetoEntity.class)
            .setParameter("documentoId", documentoId)
            .setParameter("empresaId", empresaId)
            .getResultStream()
            .findFirst()
            .orElseThrow(DocumentoOperacionalNaoEncontradoException::new);
        return new DocumentoParaDownload(documento.getNomeArquivo(), documento.getUrlArmazenamento(),
            documento.getHashArquivoSha256());
    }

    @Override
    public byte[] ler(String chave) throws IOException {
        return storage.read(chave);
    }
}
