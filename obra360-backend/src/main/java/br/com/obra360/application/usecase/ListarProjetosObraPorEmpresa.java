package br.com.obra360.application.usecase;

import br.com.obra360.application.model.ProjetoObra;
import br.com.obra360.application.port.out.ProjetosObraPort;
import java.util.List;

public class ListarProjetosObraPorEmpresa {
    private final ProjetosObraPort projetos;
    public ListarProjetosObraPorEmpresa(ProjetosObraPort projetos) { this.projetos = projetos; }
    public List<ProjetoObra> executar(long empresaId) { return projetos.listarPorEmpresa(empresaId); }
}
