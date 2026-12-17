package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.GerenciarAcessoExternoPort;

public final class RevogarAcessoExterno {
    private final GerenciarAcessoExternoPort accesses;

    public RevogarAcessoExterno(GerenciarAcessoExternoPort accesses) {
        this.accesses = accesses;
    }

    public void executar(long empresaId, long usuarioAutorId, long acessoId) {
        if (empresaId < 1 || usuarioAutorId < 1 || acessoId < 1) {
            throw new IllegalArgumentException("Identificadores de acesso externo inválidos.");
        }
        accesses.revogar(empresaId, usuarioAutorId, acessoId);
    }
}
