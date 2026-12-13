package br.com.obra360.application.port.out;

import java.util.List;
import java.util.Map;

public interface RecursosHumanosConsultaPort {
    Page listar(long empresaId, String recurso, int pagina, int tamanho, Long funcionarioId, Long folhaId, String busca);
    Map<String, Object> detalhes(long empresaId, String recurso, long id);
    List<Map<String, Object>> opcoes(long empresaId, String recurso, String busca, Long departamentoId, Long projetoObraId);
    Map<String, Object> resumo(long empresaId);
    record Page(List<Map<String, Object>> items, long total, int page, int size) { }
}
