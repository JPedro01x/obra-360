package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.exception.DocumentoOperacionalNaoEncontradoException;
import br.com.obra360.application.exception.TituloDocumentoVersaoDivergenteException;
import br.com.obra360.application.model.DocumentoProjeto;
import br.com.obra360.application.model.NovoDocumentoProjetoUpload;
import br.com.obra360.application.port.out.EnviarDocumentoProjetoPort;
import br.com.obra360.application.port.out.ArquivoPrivadoPort;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.domain.entity.DocumentoProjetoEntity;
import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.entity.ProjetoObraEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.io.IOException;

@Repository
public class EnviarDocumentoProjetoJpaAdapter implements EnviarDocumentoProjetoPort {
    private final EntityManager entityManager;
    private final ArquivoPrivadoPort storage;
    private final OperacaoService operation;

    public EnviarDocumentoProjetoJpaAdapter(EntityManager entityManager, ArquivoPrivadoPort storage,
        OperacaoService operation) {
        this.entityManager = entityManager;
        this.storage = storage;
        this.operation = operation;
    }

    @Override
    @Transactional
    public DocumentoProjeto salvar(long empresaId, long usuarioAutorId, NovoDocumentoProjetoUpload comando,
        String hashSha256) throws IOException {
        ProjetoObraEntity projeto = entityManager.find(ProjetoObraEntity.class,
            comando.projetoObraId(), LockModeType.PESSIMISTIC_WRITE);
        if (projeto == null || !Long.valueOf(empresaId).equals(projeto.getEmpresaId())) {
            throw new DocumentoOperacionalNaoEncontradoException();
        }

        int versao = 1;
        if (comando.documentoAnteriorId() != null) {
            DocumentoProjetoEntity anterior = entityManager.find(DocumentoProjetoEntity.class,
                comando.documentoAnteriorId());
            if (anterior == null || !anterior.getProjetoObraId().equals(comando.projetoObraId())) {
                throw new DocumentoOperacionalNaoEncontradoException();
            }
            if (!anterior.getTitulo().equals(comando.titulo())) {
                throw new TituloDocumentoVersaoDivergenteException();
            }
            Integer maiorVersao = entityManager.createQuery(
                    "select max(d.versao) from DocumentoProjetoEntity d where d.projetoObraId=:projeto and d.titulo=:titulo",
                    Integer.class)
                .setParameter("projeto", comando.projetoObraId())
                .setParameter("titulo", comando.titulo())
                .getSingleResult();
            versao = (maiorVersao == null ? 0 : maiorVersao) + 1;
        }

        String chave = storage.put(comando.conteudo());
        DocumentoProjetoEntity entidade = DocumentoProjetoEntity.builder()
            .projetoObraId(comando.projetoObraId())
            .titulo(comando.titulo())
            .tipoDocumento(comando.tipoDocumento())
            .nomeArquivo(comando.nomeArquivo())
            .urlArmazenamento(chave)
            .hashArquivoSha256(hashSha256)
            .versao(versao)
            .build();
        entityManager.persist(entidade);
        operation.audit("ENVIAR_DOCUMENTO", "documento_projeto", entidade.getId(), usuarioAutorId);
        return toModel(entidade);
    }

    private static DocumentoProjeto toModel(DocumentoProjetoEntity entity) {
        return new DocumentoProjeto(entity.getId(), entity.getProjetoObraId(), entity.getTitulo(),
            entity.getTipoDocumento(), entity.getNomeArquivo(), entity.getUrlArmazenamento(),
            entity.getHashArquivoSha256(), entity.getVersao(), entity.getDataCriacao(), entity.isArquivado());
    }
}
