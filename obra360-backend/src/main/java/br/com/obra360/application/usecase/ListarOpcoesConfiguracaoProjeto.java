package br.com.obra360.application.usecase;

import br.com.obra360.application.model.OpcoesConfiguracaoProjeto;
import br.com.obra360.application.port.out.ProjetoConfiguracaoReadPort;

public final class ListarOpcoesConfiguracaoProjeto {
    private final ProjetoConfiguracaoReadPort projects;

    public ListarOpcoesConfiguracaoProjeto(ProjetoConfiguracaoReadPort projects) {
        this.projects = projects;
    }

    public OpcoesConfiguracaoProjeto executar(long empresaId, long projetoId) {
        return projects.listarOpcoes(empresaId, projetoId);
    }
}
