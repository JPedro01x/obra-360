package br.com.obra360.application.usecase;

import br.com.obra360.application.model.AcessoExterno;
import br.com.obra360.application.model.NovoAcessoExterno;
import br.com.obra360.application.port.out.GerenciarAcessoExternoPort;

public final class ConcederAcessoExterno {
    private final GerenciarAcessoExternoPort accesses;

    public ConcederAcessoExterno(GerenciarAcessoExternoPort accesses) {
        this.accesses = accesses;
    }

    public AcessoExterno executar(long empresaId, long usuarioAutorId, NovoAcessoExterno acesso) {
        if (empresaId < 1 || usuarioAutorId < 1 || acesso == null
                || acesso.usuarioId() == null || acesso.usuarioId() < 1
                || acesso.projetoObraId() == null || acesso.projetoObraId() < 1
                || (acesso.unidadeImobiliariaId() != null && acesso.unidadeImobiliariaId() < 1)
                || (acesso.fornecedorB2bId() != null && acesso.fornecedorB2bId() < 1)) {
            throw new IllegalArgumentException("Dados de acesso externo inválidos.");
        }
        return accesses.conceder(empresaId, usuarioAutorId, acesso);
    }
}
