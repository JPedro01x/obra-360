package br.com.obra360.application.usecase;

import br.com.obra360.application.model.SessaoRenovada;
import br.com.obra360.application.port.out.RenovarSessaoPort;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RenovarSessaoTest {
    @Test
    void delegatesRefreshCredentialAndReturnsRenewedSession() {
        var port = mock(RenovarSessaoPort.class);
        var renewed = new SessaoRenovada("new-access", "same-refresh");
        when(port.renovar("refresh-token")).thenReturn(Optional.of(renewed));

        var result = new RenovarSessao(port).executar("refresh-token");

        assertEquals(Optional.of(renewed), result);
        verify(port).renovar("refresh-token");
    }

    @Test
    void renewedTokensAreRedactedFromStringRepresentation() {
        var renewed = new SessaoRenovada("access-secret", "refresh-secret");

        assertFalse(renewed.toString().contains("access-secret"));
        assertFalse(renewed.toString().contains("refresh-secret"));
    }
}
