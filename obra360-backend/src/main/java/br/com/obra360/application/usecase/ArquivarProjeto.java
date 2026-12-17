package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.ConfirmacaoArquivamentoInvalidaException;
import br.com.obra360.application.model.ProjetoParaArquivamento;
import br.com.obra360.application.port.out.ProjetoArquivamentoPort;

public final class ArquivarProjeto {
    private final ProjetoArquivamentoPort projects;

    public ArquivarProjeto(ProjetoArquivamentoPort projects) {
        this.projects = projects;
    }

    public void executar(long empresaId, long projetoId, String confirmacao, long usuarioAutorId) {
        ProjetoParaArquivamento project = projects.buscar(empresaId, projetoId);
        if (confirmacao == null || !confirmacao.trim().equals(project.nome())) {
            throw new ConfirmacaoArquivamentoInvalidaException();
        }
        if (!project.arquivado()) projects.arquivar(empresaId, projetoId, usuarioAutorId);
    }
}
