package br.com.obra360.application.port.out;

import java.util.List;
import java.util.Map;

public interface WorkspaceOptionsPort {
    List<Map<String, Object>> buscar(long empresaId, String recurso, String busca,
            Long projetoObraId, Long contratoServicoId, Long ordemServicoId);
    List<Map<String, Object>> propostas(long empresaId, long requisicaoCompraId, String busca);
}
