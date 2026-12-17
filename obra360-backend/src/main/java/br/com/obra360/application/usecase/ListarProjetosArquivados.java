package br.com.obra360.application.usecase;

import br.com.obra360.application.model.ProjetoParaArquivamento;
import br.com.obra360.application.port.out.ProjetoArquivamentoPort;

import java.util.List;

public final class ListarProjetosArquivados {
    private final ProjetoArquivamentoPort projects;

    public ListarProjetosArquivados(ProjetoArquivamentoPort projects) {
        this.projects = projects;
    }

    public List<ProjetoParaArquivamento> executar(long empresaId, int pagina) {
        return projects.listarArquivados(empresaId, pagina);
    }
}
