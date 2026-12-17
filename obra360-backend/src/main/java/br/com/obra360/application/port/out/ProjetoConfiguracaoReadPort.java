package br.com.obra360.application.port.out;

import br.com.obra360.application.model.EquipeDisponivelProjeto;
import br.com.obra360.application.model.OpcoesConfiguracaoProjeto;
import java.util.List;

public interface ProjetoConfiguracaoReadPort {
    List<EquipeDisponivelProjeto> listarEquipesDisponiveis(long empresaId, long projetoId);
    OpcoesConfiguracaoProjeto listarOpcoes(long empresaId, long projetoId);
}
