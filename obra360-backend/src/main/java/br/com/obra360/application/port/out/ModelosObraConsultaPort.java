package br.com.obra360.application.port.out;

import java.util.List;
import java.util.Map;

public interface ModelosObraConsultaPort {
    Pagina listar(long empresaId, long projetoObraId, int pagina, int tamanho, boolean incluirArquivados);
    Map<String, Object> detalhes(long empresaId, long modeloId);

    record Pagina(List<Map<String, Object>> items, long total, int page, int size) { }
}
