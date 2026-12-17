package br.com.obra360.application.usecase;

import br.com.obra360.application.model.AtribuicaoResponsaveisProjeto;
import br.com.obra360.application.port.out.AtribuirResponsaveisProjetoPort;

public final class AtribuirResponsaveisProjetoUseCase {
    private final AtribuirResponsaveisProjetoPort assignments;

    public AtribuirResponsaveisProjetoUseCase(AtribuirResponsaveisProjetoPort assignments) {
        this.assignments = assignments;
    }

    public int executar(long empresaId, long projetoId, long usuarioAutorId,
                        AtribuicaoResponsaveisProjeto atribuicao) {
        return assignments.atribuir(empresaId, projetoId, usuarioAutorId, atribuicao);
    }
}
