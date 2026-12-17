package br.com.obra360.application.usecase;

import br.com.obra360.application.model.OcorrenciaQualidade;
import br.com.obra360.application.port.out.QualidadeSegurancaPort;

public final class AtualizarStatusOcorrenciaQualidade {
    private final QualidadeSegurancaPort ocorrencias;

    public AtualizarStatusOcorrenciaQualidade(QualidadeSegurancaPort ocorrencias) {
        this.ocorrencias = ocorrencias;
    }

    public OcorrenciaQualidade executar(Long ocorrenciaId, String novoStatus) {
        return ocorrencias.atualizarStatus(ocorrenciaId, novoStatus);
    }
}
