package br.com.obra360.application.usecase;

import br.com.obra360.application.model.SessaoUsuarioResumo;
import br.com.obra360.application.port.out.GerenciarSessoesPort;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GerenciarSessoesTest {
    @Test
    void delegatesListingRevocationLogoutAndRevokeAll() {
        var port = mock(GerenciarSessoesPort.class);
        var session = new SessaoUsuarioResumo("session-1", OffsetDateTime.parse("2026-12-11T10:00:00Z"),
            OffsetDateTime.parse("2026-12-12T10:00:00Z"), true);
        when(port.listar(5L, "session-1")).thenReturn(List.of(session));
        when(port.revogar(5L, "session-2")).thenReturn(true);
        when(port.encerrar(5L, "session-1")).thenReturn(true);
        var useCase = new GerenciarSessoes(port);

        assertEquals(List.of(session), useCase.listar(5L, "session-1"));
        assertTrue(useCase.revogar(5L, "session-2"));
        assertTrue(useCase.encerrar(5L, "session-1"));
        useCase.revogarTodas(5L);

        verify(port).listar(5L, "session-1");
        verify(port).revogar(5L, "session-2");
        verify(port).encerrar(5L, "session-1");
        verify(port).revogarTodas(5L);
    }
}
