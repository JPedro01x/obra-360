package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.exception.ConfirmacaoDocumentoInvalidaException;
import br.com.obra360.application.exception.DocumentoOperacionalNaoEncontradoException;
import br.com.obra360.application.model.DocumentoProjeto;
import br.com.obra360.application.port.out.ArquivarDocumentoProjetoPort;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.domain.entity.DocumentoProjetoEntity;
import br.com.obra360.domain.entity.ProjetoObraEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class ArquivarDocumentoProjetoJpaAdapter implements ArquivarDocumentoProjetoPort {
    private final EntityManager entityManager;
    private final OperacaoService operation;

    public ArquivarDocumentoProjetoJpaAdapter(EntityManager entityManager, OperacaoService operation) {
        this.entityManager = entityManager;
        this.operation = operation;
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentoProjeto buscar(long empresaId, long documentoId) {
        return entityManager.createQuery("""
            select d from DocumentoProjetoEntity d
            where d.id = :documentoId
              and d.projetoObraId in (select p.id from ProjetoObraEntity p where p.empresaId = :empresaId)
            """, DocumentoProjetoEntity.class)
            .setParameter("documentoId", documentoId)
            .setParameter("empresaId", empresaId)
            .getResultStream()
            .findFirst()
            .map(ArquivarDocumentoProjetoJpaAdapter::toModel)
            .orElseThrow(DocumentoOperacionalNaoEncontradoException::new);
    }

    @Override
    @Transactional
    public void arquivar(long empresaId, long documentoId, String tituloConfirmado, long usuarioAutorId) {
        DocumentoProjetoEntity documento = entityManager.find(
            DocumentoProjetoEntity.class, documentoId, LockModeType.PESSIMISTIC_WRITE);
        if (documento == null) throw new DocumentoOperacionalNaoEncontradoException();

        ProjetoObraEntity projeto = operation.project(documento.getProjetoObraId());
        if (!Long.valueOf(empresaId).equals(projeto.getEmpresaId())) {
            throw new DocumentoOperacionalNaoEncontradoException();
        }
        if (!documento.getTitulo().equals(tituloConfirmado)) {
            throw new ConfirmacaoDocumentoInvalidaException();
        }
        if (documento.isArquivado()) return;

        documento.setArquivado(true);
        operation.audit("ARQUIVAR_DOCUMENTO", "documento_projeto", documentoId, usuarioAutorId);
    }

    private static DocumentoProjeto toModel(DocumentoProjetoEntity entity) {
        return new DocumentoProjeto(entity.getId(), entity.getProjetoObraId(), entity.getTitulo(),
            entity.getTipoDocumento(), entity.getNomeArquivo(), entity.getUrlArmazenamento(),
            entity.getHashArquivoSha256(), entity.getVersao(), entity.getDataCriacao(), entity.isArquivado());
    }
}
