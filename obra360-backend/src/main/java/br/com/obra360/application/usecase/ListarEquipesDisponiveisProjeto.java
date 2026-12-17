package br.com.obra360.application.usecase;

import br.com.obra360.application.model.EquipeDisponivelProjeto;
import br.com.obra360.application.port.out.ProjetoConfiguracaoReadPort;
import java.util.List;

public final class ListarEquipesDisponiveisProjeto {
    private final ProjetoConfiguracaoReadPort projects;

    public ListarEquipesDisponiveisProjeto(ProjetoConfiguracaoReadPort projects) {
        this.projects = projects;
    }

    public List<EquipeDisponivelProjeto> executar(long empresaId, long projetoId) {
        return projects.listarEquipesDisponiveis(empresaId, projetoId);
    }
}
