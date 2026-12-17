package br.com.obra360.application.usecase;

import br.com.obra360.application.model.OcorrenciaQualidade;
import br.com.obra360.application.port.out.QualidadeSegurancaPort;

public final class RegistrarOcorrenciaQualidade {
    private final QualidadeSegurancaPort ocorrencias;

    public RegistrarOcorrenciaQualidade(QualidadeSegurancaPort ocorrencias) {
        this.ocorrencias = ocorrencias;
    }

    public OcorrenciaQualidade executar(OcorrenciaQualidade ocorrencia) {
        return ocorrencias.registrar(ocorrencia);
    }
}
