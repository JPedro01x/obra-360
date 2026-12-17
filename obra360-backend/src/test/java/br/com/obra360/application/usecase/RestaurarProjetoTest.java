package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.ProjetoArquivamentoPort;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class RestaurarProjetoTest {
    @Test
    void restoresThroughProjectPortUsingTenantAndActor() {
        ProjetoArquivamentoPort port = mock(ProjetoArquivamentoPort.class);
        var useCase = new RestaurarProjeto(port);

        useCase.executar(7L, 21L, 42L);

        verify(port).restaurar(7L, 21L, 42L);
    }
}
