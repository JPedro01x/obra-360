package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.CopiarEquipeProjetoPort;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class CopiarEquipeProjetoTest {
    @Test
    void delegatesCopyUsingTenantTargetSourceAndActor() {
        var port = mock(CopiarEquipeProjetoPort.class);
        var useCase = new CopiarEquipeProjeto(port);

        useCase.executar(7L, 21L, 34L, 42L);

        verify(port).copiar(7L, 21L, 34L, 42L);
    }
}
