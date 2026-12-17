package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.ProjetoArquivamentoPort;

public final class RestaurarProjeto {
    private final ProjetoArquivamentoPort projects;

    public RestaurarProjeto(ProjetoArquivamentoPort projects) {
        this.projects = projects;
    }

    public void executar(long empresaId, long projetoId, long usuarioAutorId) {
        projects.restaurar(empresaId, projetoId, usuarioAutorId);
    }
}
