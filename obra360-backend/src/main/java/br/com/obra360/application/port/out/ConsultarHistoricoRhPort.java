package br.com.obra360.application.port.out;

import br.com.obra360.application.model.PaginaHistoricoRh;

public interface ConsultarHistoricoRhPort {
    PaginaHistoricoRh consultar(long empresaId, long usuarioAutorId, Long funcionarioId, int page, int size);
}
