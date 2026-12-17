package br.com.obra360.application.usecase;

import br.com.obra360.application.model.ProjetoObra;
import br.com.obra360.application.port.out.ProjetosObraPort;
import java.util.List;

public class ListarProjetosObra {
    private final ProjetosObraPort projetos;
    public ListarProjetosObra(ProjetosObraPort projetos) { this.projetos = projetos; }
    public List<ProjetoObra> executar() { return projetos.listarTodos(); }
}
