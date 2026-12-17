package br.com.obra360.application.usecase;

import br.com.obra360.application.model.PaginaHistoricoRh;
import br.com.obra360.application.port.out.ConsultarHistoricoRhPort;

public class ConsultarHistoricoRh {
    private final ConsultarHistoricoRhPort historico;

    public ConsultarHistoricoRh(ConsultarHistoricoRhPort historico) {
        this.historico = historico;
    }

    public PaginaHistoricoRh executar(long empresaId, long usuarioAutorId, Long funcionarioId, int page, int size) {
        return historico.consultar(empresaId, usuarioAutorId, funcionarioId, page, size);
    }
}
