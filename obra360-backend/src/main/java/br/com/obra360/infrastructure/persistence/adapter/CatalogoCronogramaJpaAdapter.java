package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.CatalogoCronogramaPort;
import br.com.obra360.application.port.out.CronogramaPort.Etapa;
import br.com.obra360.domain.entity.EtapaCronogramaEntity;
import br.com.obra360.domain.repository.EtapaCronogramaRepository;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class CatalogoCronogramaJpaAdapter implements CatalogoCronogramaPort {
    private final EtapaCronogramaRepository repository;

    @Override
    @Transactional
    public Etapa criar(Etapa etapa) {
        var row = EtapaCronogramaEntity.builder()
            .id(etapa.id()).projetoObraId(etapa.projetoObraId()).nomeEtapa(etapa.nomeEtapa())
            .ordemExecucao(etapa.ordemExecucao()).dataInicioPrevista(etapa.dataInicioPrevista())
            .dataFimPrevista(etapa.dataFimPrevista()).percentualExecutado(etapa.percentualExecutado())
            .dataCriacao(etapa.dataCriacao()).build();
        return CronogramaJpaAdapter.dados(repository.save(row));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Etapa> listar(Long projetoId) {
        return repository.findByProjetoObraIdOrderByOrdemExecucaoAsc(projetoId).stream()
            .map(CronogramaJpaAdapter::dados).toList();
    }

    @Override
    @Transactional
    public Etapa atualizarProgresso(Long etapaId, BigDecimal percentual) {
        var row = repository.findById(etapaId)
            .orElseThrow(() -> new IllegalArgumentException("Etapa de cronograma não encontrada ID: " + etapaId));
        row.setPercentualExecutado(percentual);
        return CronogramaJpaAdapter.dados(repository.save(row));
    }
}
