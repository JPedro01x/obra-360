package br.com.obra360.application.service;

import br.com.obra360.application.port.out.CatalogoCronogramaPort;
import br.com.obra360.application.port.out.CronogramaPort.Etapa;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public record CronogramaDomainService(CatalogoCronogramaPort catalogo) {
    public Etapa criarEtapa(Etapa etapa) {
        return catalogo.criar(etapa);
    }

    public List<Etapa> listarEtapasPorProjeto(Long projetoObraId) {
        return catalogo.listar(projetoObraId);
    }

    public Etapa atualizarProgressoEtapa(Long etapaId, BigDecimal novoPercentual) {
        return catalogo.atualizarProgresso(etapaId, novoPercentual);
    }

    public BigDecimal calcularProgressoGeralProjeto(Long projetoObraId) {
        var etapas = catalogo.listar(projetoObraId);
        if (etapas.isEmpty()) return BigDecimal.ZERO;
        var soma = etapas.stream().map(Etapa::percentualExecutado).reduce(BigDecimal.ZERO, BigDecimal::add);
        return soma.divide(BigDecimal.valueOf(etapas.size()), 2, RoundingMode.HALF_UP);
    }
}
