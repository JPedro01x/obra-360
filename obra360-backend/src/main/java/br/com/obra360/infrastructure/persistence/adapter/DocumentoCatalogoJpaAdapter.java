package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.DocumentoProjeto;
import br.com.obra360.application.port.out.DocumentoCatalogoPort;
import br.com.obra360.domain.entity.DocumentoProjetoEntity;
import br.com.obra360.domain.repository.DocumentoProjetoRepository;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class DocumentoCatalogoJpaAdapter implements DocumentoCatalogoPort {
    private final DocumentoProjetoRepository repository;

    public DocumentoCatalogoJpaAdapter(DocumentoProjetoRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<DocumentoProjeto> listar() {
        return repository.findAll().stream().map(EnviarDocumentoProjetoJpaAdapter::toModel).toList();
    }

    @Override
    public List<DocumentoProjeto> listarPorProjeto(long projetoId) {
        return repository.findByProjetoObraId(projetoId).stream()
            .map(EnviarDocumentoProjetoJpaAdapter::toModel).toList();
    }

    @Override
    public DocumentoProjeto cadastrar(DocumentoProjeto documento) {
        var entidade = DocumentoProjetoEntity.builder().id(documento.id())
            .projetoObraId(documento.projetoObraId()).titulo(documento.titulo())
            .tipoDocumento(documento.tipoDocumento()).nomeArquivo(documento.nomeArquivo())
            .urlArmazenamento(documento.urlArmazenamento()).hashArquivoSha256(documento.hashArquivoSha256())
            .versao(documento.versao()).dataCriacao(documento.dataCriacao()).arquivado(documento.arquivado())
            .build();
        return EnviarDocumentoProjetoJpaAdapter.toModel(repository.save(entidade));
    }
}
