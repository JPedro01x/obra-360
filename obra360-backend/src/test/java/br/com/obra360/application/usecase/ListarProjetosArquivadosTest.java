package br.com.obra360.application.usecase;

import br.com.obra360.application.model.ProjetoParaArquivamento;
import br.com.obra360.application.port.out.ProjetoArquivamentoPort;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ListarProjetosArquivadosTest {
    @Test
    void listsArchivedProjectsThroughTenantScopedPort() {
        ProjetoArquivamentoPort port = mock(ProjetoArquivamentoPort.class);
        var expected = List.of(new ProjetoParaArquivamento(9L, "Projeto arquivado", true));
        when(port.listarArquivados(7L, 2)).thenReturn(expected);
        var useCase = new ListarProjetosArquivados(port);

        assertEquals(expected, useCase.executar(7L, 2));
        verify(port).listarArquivados(7L, 2);
    }
}
