package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.MedicaoFisicaDetalhesReadPort;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConsultarDetalhesMedicaoFisicaTest {
    @Test
    void delegatesHistoryAndAttachmentQueriesWithCompanyScope() {
        var port = mock(MedicaoFisicaDetalhesReadPort.class);
        var useCase = new ConsultarDetalhesMedicaoFisica(port);
        when(port.historico(7L, 20L)).thenReturn(Optional.of(List.of()));
        when(port.anexos(7L, 20L)).thenReturn(Optional.of(List.of()));

        assertEquals(List.of(), useCase.historico(7L, 20L).orElseThrow());
        assertEquals(List.of(), useCase.anexos(7L, 20L).orElseThrow());
        verify(port).historico(7L, 20L);
        verify(port).anexos(7L, 20L);
    }

    @Test
    void rejectsInvalidIdsBeforeQuery() {
        var port = mock(MedicaoFisicaDetalhesReadPort.class);
        var useCase = new ConsultarDetalhesMedicaoFisica(port);

        assertThrows(IllegalArgumentException.class, () -> useCase.historico(0L, 20L));
        assertThrows(IllegalArgumentException.class, () -> useCase.anexos(7L, 0L));
        verifyNoInteractions(port);
    }
}
