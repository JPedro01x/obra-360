package br.com.obra360.application.usecase;

import br.com.obra360.application.model.OcorrenciaQualidade;
import br.com.obra360.application.port.out.QualidadeSegurancaPort;
import java.util.List;

public final class ListarOcorrenciasQualidade {
    private final QualidadeSegurancaPort ocorrencias;

    public ListarOcorrenciasQualidade(QualidadeSegurancaPort ocorrencias) {
        this.ocorrencias = ocorrencias;
    }

    public List<OcorrenciaQualidade> executar(Long projetoObraId) {
        return ocorrencias.listarPorProjeto(projetoObraId);
    }
}
