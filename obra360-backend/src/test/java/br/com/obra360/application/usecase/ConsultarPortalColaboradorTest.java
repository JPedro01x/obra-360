package br.com.obra360.application.usecase;

import br.com.obra360.application.model.PortalColaborador;
import br.com.obra360.application.port.out.PortalColaboradorReadPort;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConsultarPortalColaboradorTest {
    @Test
    void delegatesProfileQueryWithAuthenticatedUserAndTenant() {
        PortalColaboradorReadPort port = mock(PortalColaboradorReadPort.class);
        var useCase = new ConsultarPortalColaborador(port);
        when(port.perfil(3L, 7L)).thenReturn(Optional.empty());

        assertTrue(useCase.perfil(7L, 3L).isEmpty());
        verify(port).perfil(3L, 7L);
    }

    @Test
    void rejectsInvalidPaginationBeforeCallingPersistence() {
        PortalColaboradorReadPort port = mock(PortalColaboradorReadPort.class);
        var useCase = new ConsultarPortalColaborador(port);

        assertThrows(IllegalArgumentException.class, () -> useCase.ponto(7L, 3L, -1));
        assertThrows(IllegalArgumentException.class, () -> useCase.ponto(7L, 3L, 100001));
        verifyNoInteractions(port);
    }
}
