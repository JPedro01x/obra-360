package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.ProjetoAcessoClientePort;

public final class AtualizarUnidadeAcessoCliente {
    private final ProjetoAcessoClientePort clientAccess;

    public AtualizarUnidadeAcessoCliente(ProjetoAcessoClientePort clientAccess) {
        this.clientAccess = clientAccess;
    }

    public void executar(long empresaId, long projetoId, long acessoId, long unidadeId, long usuarioAutorId) {
        clientAccess.atualizarUnidade(empresaId, projetoId, acessoId, unidadeId, usuarioAutorId);
    }
}
