package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.DocumentoRhResumo;
import br.com.obra360.application.port.out.AtualizarStatusDocumentoRhPort;
import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.entity.RhDocumentoEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class AtualizarStatusDocumentoRhJpaAdapter implements AtualizarStatusDocumentoRhPort {
    private final EntityManager entityManager;

    public AtualizarStatusDocumentoRhJpaAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public DocumentoRhResumo atualizar(long empresaId, long usuarioAutorId, long documentoId,
                                       boolean arquivado, long versao) {
        var document = entityManager.find(RhDocumentoEntity.class, documentoId, LockModeType.PESSIMISTIC_WRITE);
        if (document == null || !Long.valueOf(empresaId).equals(document.getEmpresaId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (document.getVersao() != versao) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Documento alterado. Atualize a lista.");
        }
        document.setArquivado(arquivado);
        entityManager.flush();
        entityManager.persist(LogAuditoriaEntity.builder().empresaId(empresaId).usuarioId(usuarioAutorId)
                .acao(arquivado ? "RH_ARQUIVAR_DOCUMENTO" : "RH_REATIVAR_DOCUMENTO")
                .entidadeAfetada("rh_documento").entidadeId(documentoId).build());
        return new DocumentoRhResumo(document.getId(), document.getEmpresaId(), document.getCriadoEm(),
                document.getVersao(), document.getFuncionarioId(), document.getUsuarioId(), document.getGrupo(),
                document.getNumeroVersao(), document.getDocumentoAnteriorId(), document.getTitulo(),
                document.getCategoria(), document.getNomeArquivo(), document.getTipoArquivo(), document.getTamanho(),
                document.getSha256(), document.getDataValidade(), document.getArquivado());
    }
}
