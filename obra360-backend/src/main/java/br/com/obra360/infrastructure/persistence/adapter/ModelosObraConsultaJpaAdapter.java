package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.ModelosObraConsultaPort;
import br.com.obra360.application.service.ModeloDocumentoService;
import br.com.obra360.application.service.ModeloReferenciaService;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.domain.entity.ModeloObraEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Repository
@RequiredArgsConstructor
public class ModelosObraConsultaJpaAdapter implements ModelosObraConsultaPort {
    private final EntityManager em;
    private final OperacaoService operation;
    private final ModeloDocumentoService documents;
    private final ModeloReferenciaService references;

    @Override
    @Transactional(readOnly = true)
    public Pagina listar(long empresaId, long projetoObraId, int pagina, int tamanho, boolean incluirArquivados) {
        operation.project(projetoObraId);
        String where = " from ModeloObraEntity e where e.empresaId=:empresa and e.projetoObraId=:projeto"
                + (incluirArquivados ? "" : " and e.arquivado=false");
        var rows = em.createQuery("select e" + where + " order by e.atualizadoEm desc,e.id desc", ModeloObraEntity.class)
                .setParameter("empresa", empresaId).setParameter("projeto", projetoObraId)
                .setFirstResult(pagina * tamanho).setMaxResults(tamanho).getResultList();
        long total = em.createQuery("select count(e)" + where, Long.class)
                .setParameter("empresa", empresaId).setParameter("projeto", projetoObraId).getSingleResult();
        return new Pagina(rows.stream().map(this::summary).toList(), total, pagina, tamanho);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> detalhes(long empresaId, long modeloId) {
        var model = em.find(ModeloObraEntity.class, modeloId, LockModeType.NONE);
        if (model == null || !Objects.equals(model.getEmpresaId(), empresaId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        operation.project(model.getProjetoObraId());
        var result = new LinkedHashMap<>(summary(model));
        result.put("documento", documents.decode(model.getDocumento()));
        result.put("referencia", references.find(model.getReferenciaId(), empresaId));
        result.put("unidadePublicadaId", model.getUnidadePublicadaId());
        result.put("revisaoPublicada", model.getUnidadePublicadaId() == null
                ? null : Objects.requireNonNullElse(model.getRevisaoPublicada(), model.getRevisao()));
        return result;
    }

    private Map<String, Object> summary(ModeloObraEntity model) {
        return Map.of("id", model.getId(), "projetoObraId", model.getProjetoObraId(), "nome", model.getNome(),
                "arquivado", model.isArquivado(), "versao", model.getVersao(), "revisao", model.getRevisao(),
                "atualizadoEm", model.getAtualizadoEm());
    }
}
