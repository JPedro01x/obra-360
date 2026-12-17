package br.com.obra360.application.port.out;

import br.com.obra360.application.model.AcessoExterno;
import br.com.obra360.application.model.NovoAcessoExterno;

public interface GerenciarAcessoExternoPort {
    AcessoExterno conceder(long empresaId, long usuarioAutorId, NovoAcessoExterno acesso);
    void revogar(long empresaId, long usuarioAutorId, long acessoId);
}
