package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.AlterarSenhaPort;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AlterarSenhaUseCaseTest {
    @Test
    void delegatesAuthenticatedUserAndBothPasswordValuesToPort() {
        var port = mock(AlterarSenhaPort.class);

        new AlterarSenha(port).executar(42L, "senha-atual", "senha-nova");

        verify(port).alterar(42L, "senha-atual", "senha-nova");
    }
}
