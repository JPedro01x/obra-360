package br.com.obra360.application.port.out;

import br.com.obra360.application.model.FalhaMensageriaRegistro;
import br.com.obra360.application.model.PaginaFalhasMensageria;
import br.com.obra360.application.model.ResultadoReprocessamentoMensageria;

public interface MensageriaQuarentenaPort {
    void registrar(FalhaMensageriaRegistro falha);
    PaginaFalhasMensageria listar(long empresaId, int page, int size);
    ResultadoReprocessamentoMensageria reprocessar(long empresaId, String falhaId, long operadorId);
}
