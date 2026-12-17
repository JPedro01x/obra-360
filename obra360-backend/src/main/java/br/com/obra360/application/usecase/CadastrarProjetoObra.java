package br.com.obra360.application.usecase;

import br.com.obra360.application.model.ProjetoObra;
import br.com.obra360.application.port.out.ProjetosObraPort;

public class CadastrarProjetoObra {
    private final ProjetosObraPort projetos;
    public CadastrarProjetoObra(ProjetosObraPort projetos) { this.projetos = projetos; }
    public ProjetoObra executar(ProjetoObra projeto) { return projetos.salvar(projeto); }
}
