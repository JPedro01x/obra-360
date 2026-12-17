package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.OcorrenciaQualidade;
import br.com.obra360.application.port.out.QualidadeSegurancaPort;
import br.com.obra360.domain.entity.OcorrenciaQualidadeEntity;
import br.com.obra360.domain.repository.OcorrenciaQualidadeRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Repository
@Transactional
public class QualidadeSegurancaJpaAdapter implements QualidadeSegurancaPort {
    private final OcorrenciaQualidadeRepository repository;

    public QualidadeSegurancaJpaAdapter(OcorrenciaQualidadeRepository repository) {
        this.repository = repository;
    }

    @Override
    public OcorrenciaQualidade registrar(OcorrenciaQualidade ocorrencia) {
        return toModel(repository.save(toEntity(ocorrencia)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<OcorrenciaQualidade> listarPorProjeto(Long projetoObraId) {
        return repository.findByProjetoObraId(projetoObraId).stream().map(QualidadeSegurancaJpaAdapter::toModel).toList();
    }

    @Override
    public OcorrenciaQualidade atualizarStatus(Long ocorrenciaId, String novoStatus) {
        OcorrenciaQualidadeEntity ocorrencia = repository.findById(ocorrenciaId)
            .orElseThrow(() -> new IllegalArgumentException("Ocorrência de qualidade não encontrada ID: " + ocorrenciaId));
        ocorrencia.setStatusPlanoAcao(novoStatus);
        return toModel(repository.save(ocorrencia));
    }

    private static OcorrenciaQualidadeEntity toEntity(OcorrenciaQualidade model) {
        return OcorrenciaQualidadeEntity.builder()
            .id(model.id())
            .projetoObraId(model.projetoObraId())
            .responsavelId(model.responsavelId())
            .titulo(model.titulo())
            .normaRegulamentadora(model.normaRegulamentadora())
            .grauSeveridade(model.grauSeveridade())
            .statusPlanoAcao(model.statusPlanoAcao())
            .dataCriacao(model.dataCriacao())
            .build();
    }

    private static OcorrenciaQualidade toModel(OcorrenciaQualidadeEntity entity) {
        return new OcorrenciaQualidade(entity.getId(), entity.getProjetoObraId(), entity.getResponsavelId(),
            entity.getTitulo(), entity.getNormaRegulamentadora(), entity.getGrauSeveridade(),
            entity.getStatusPlanoAcao(), entity.getDataCriacao());
    }
}
