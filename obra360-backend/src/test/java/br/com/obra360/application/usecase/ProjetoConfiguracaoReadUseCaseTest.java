package br.com.obra360.application.usecase;

import br.com.obra360.application.model.EquipeDisponivelProjeto;
import br.com.obra360.application.model.EquipeOpcaoProjeto;
import br.com.obra360.application.model.FuncionarioOpcaoProjeto;
import br.com.obra360.application.model.OpcoesConfiguracaoProjeto;
import br.com.obra360.application.model.LojaMaterialProjeto;
import br.com.obra360.application.model.ProjetoConfiguracaoResumo;
import br.com.obra360.application.port.out.ProjetoConfiguracaoReadPort;
import br.com.obra360.application.port.out.ResolverCepProjetoPort;
import br.com.obra360.application.port.out.BuscarLojasMaterialProjetoPort;
import br.com.obra360.application.port.out.ConsultarConfiguracaoProjetoPort;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.io.IOException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProjetoConfiguracaoReadUseCaseTest {
    @Test
    void listsAvailableTeamsForTheRequestedCompanyAndProject() {
        var port = mock(ProjetoConfiguracaoReadPort.class);
        var expected = List.of(new EquipeDisponivelProjeto(8L, "Equipe elétrica", "Projeto B"));
        when(port.listarEquipesDisponiveis(2L, 4L)).thenReturn(expected);

        var result = new ListarEquipesDisponiveisProjeto(port).executar(2L, 4L);

        assertEquals(expected, result);
        verify(port).listarEquipesDisponiveis(2L, 4L);
    }

    @Test
    void listsAssignmentOptionsWithoutExposingPersistenceEntities() {
        var port = mock(ProjetoConfiguracaoReadPort.class);
        var expected = new OpcoesConfiguracaoProjeto(
                List.of(new FuncionarioOpcaoProjeto(15L, "Pessoa", false, 0L)),
                List.of(new EquipeOpcaoProjeto(8L, "Equipe elétrica")));
        when(port.listarOpcoes(2L, 4L)).thenReturn(expected);

        var result = new ListarOpcoesConfiguracaoProjeto(port).executar(2L, 4L);

        assertEquals(expected, result);
        verify(port).listarOpcoes(2L, 4L);
    }

    @Test
    void resolvesCepForTheRequestedCompanyAndProjectThroughPort() {
        var port = mock(ResolverCepProjetoPort.class);
        when(port.resolver(2L, 4L, "60000-000")).thenReturn("Fortaleza");

        var result = new ResolverCepProjeto(port).executar(2L, 4L, "60000-000");

        assertEquals("Fortaleza", result);
        verify(port).resolver(2L, 4L, "60000-000");
    }

    @Test
    void searchesStoresForTheRequestedProjectsMaterialThroughPort() throws IOException, InterruptedException {
        var port = mock(BuscarLojasMaterialProjetoPort.class);
        var expected = List.of(new LojaMaterialProjeto("Depósito Central", "Centro", "https://maps.example/store"));
        when(port.buscar(2L, 4L, 9L, "Fortaleza")).thenReturn(expected);

        var result = new BuscarLojasMaterialProjeto(port).executar(2L, 4L, 9L, "Fortaleza");

        assertEquals(expected, result);
        verify(port).buscar(2L, 4L, 9L, "Fortaleza");
    }

    @Test
    void summarizesProjectConfigurationWithRoleBasedSectionsThroughPort() {
        var port = mock(ConsultarConfiguracaoProjetoPort.class);
        var expected = new ProjetoConfiguracaoResumo(Map.of("projetoObraId", 4L, "etapas", List.of()));
        when(port.consultar(2L, 4L, true, false)).thenReturn(expected);

        var result = new ConsultarConfiguracaoProjeto(port).executar(2L, 4L, true, false);

        assertEquals(expected, result);
        verify(port).consultar(2L, 4L, true, false);
    }
}
