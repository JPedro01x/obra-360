package br.com.obra360.application.port.out;

import br.com.obra360.application.model.ResultadoExportacaoFolha;

public interface PreparacaoTrabalhistaPort {
    long contarFuncionariosAtivos(Long empresaId);
    ResultadoExportacaoFolha carregarExportacao(Long empresaId, long folhaId, long actorId);
}
