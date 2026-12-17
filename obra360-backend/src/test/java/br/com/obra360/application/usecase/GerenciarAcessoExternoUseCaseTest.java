package br.com.obra360.application.usecase;

import br.com.obra360.application.model.AcessoExterno;
import br.com.obra360.application.model.NovoAcessoExterno;
import br.com.obra360.application.port.out.GerenciarAcessoExternoPort;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GerenciarAcessoExternoUseCaseTest {
    @Test void concederValidaIdentificadoresEDelegaSemAlterarModelo() {
        var port = mock(GerenciarAcessoExternoPort.class);
        var useCase = new ConcederAcessoExterno(port);
        var request = new NovoAcessoExterno(4L, 8L, 12L, null);
        var expected = new AcessoExterno(15L, 2L, 4L, "CLIENTE", 8L, 12L, null);
        when(port.conceder(2, 1, request)).thenReturn(expected);

        assertEquals(expected, useCase.executar(2, 1, request));
        verify(port).conceder(2, 1, request);
    }

    @Test void concederRejeitaDadosInvalidosAntesDaPersistencia() {
        var port = mock(GerenciarAcessoExternoPort.class);
        var useCase = new ConcederAcessoExterno(port);

        assertThrows(IllegalArgumentException.class,
                () -> useCase.executar(0, 1, new NovoAcessoExterno(4L, 8L, null, null)));
        assertThrows(IllegalArgumentException.class,
                () -> useCase.executar(2, 1, new NovoAcessoExterno(4L, 8L, -1L, null)));
        verifyNoInteractions(port);
    }

    @Test void revogarValidaIdentificadoresAntesDaPersistencia() {
        var port = mock(GerenciarAcessoExternoPort.class);
        var useCase = new RevogarAcessoExterno(port);

        assertThrows(IllegalArgumentException.class, () -> useCase.executar(2, 1, 0));
        verifyNoInteractions(port);
    }
}
