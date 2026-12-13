package br.com.obra360.application.port.out;

import java.util.List;
import java.util.Map;

public interface WorkspaceListPort {
    record Page(List<Map<String, Object>> items, long total, int page, int size) { }
    Page listar(long empresaId, String recurso, int pagina, int tamanho);
}
