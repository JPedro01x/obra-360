package br.com.obra360.application.port.out;

import br.com.obra360.application.model.OcorrenciaQualidade;
import java.util.List;

public interface QualidadeSegurancaPort {
    OcorrenciaQualidade registrar(OcorrenciaQualidade ocorrencia);
    List<OcorrenciaQualidade> listarPorProjeto(Long projetoObraId);
    OcorrenciaQualidade atualizarStatus(Long ocorrenciaId, String novoStatus);
}
