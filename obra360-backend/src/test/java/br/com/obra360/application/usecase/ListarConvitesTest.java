package br.com.obra360.application.usecase;

import br.com.obra360.application.model.ConviteResumo;
import br.com.obra360.application.port.out.ConvitesReadPort;
import org.junit.jupiter.api.Test;
import java.time.OffsetDateTime;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ListarConvitesTest {
    private final ConvitesReadPort port = mock(ConvitesReadPort.class);
    private final ListarConvites useCase = new ListarConvites(port);

    @Test void rejeitaEmpresaInvalidaAntesDeConsultarPorta() {
        assertThrows(IllegalArgumentException.class, () -> useCase.executar(null));
        assertThrows(IllegalArgumentException.class, () -> useCase.executar(0L));
        verifyNoInteractions(port);
    }

    @Test void delegaConsultaDeConvitesDoTenantEDevolveResumoSemCredenciais() {
        var expected = List.of(new ConviteResumo("invite-id", "colab@empresa.test", "COLABORADOR",
            OffsetDateTime.parse("2026-12-13T12:00:00Z"), false, false));
        when(port.listar(7L)).thenReturn(expected);
        assertEquals(expected, useCase.executar(7L));
        verify(port).listar(7L);
    }
}
