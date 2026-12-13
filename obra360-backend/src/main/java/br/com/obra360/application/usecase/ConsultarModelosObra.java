package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.ModelosObraConsultaException;
import br.com.obra360.application.port.out.ModelosObraConsultaPort;
import java.util.Map;

public final class ConsultarModelosObra {
    private final ModelosObraConsultaPort port;

    public ConsultarModelosObra(ModelosObraConsultaPort port) { this.port = port; }

    public ModelosObraConsultaPort.Pagina listar(long empresaId, long projetoObraId, int pagina, int tamanho, boolean incluirArquivados) {
        validarPagina(pagina, tamanho);
        return port.listar(empresaId, projetoObraId, pagina, tamanho, incluirArquivados);
    }

    public Map<String, Object> detalhes(long empresaId, long modeloId) {
        return port.detalhes(empresaId, modeloId);
    }

    private void validarPagina(int pagina, int tamanho) {
        if (pagina < 0 || pagina > 100000 || tamanho < 1 || tamanho > 100) {
            throw new ModelosObraConsultaException("Página inválida.");
        }
    }
}
