package br.com.obra360.application.usecase;

import br.com.obra360.application.model.AtualizacaoContaUsuario;
import br.com.obra360.application.model.UsuarioContaAtualizado;
import br.com.obra360.application.port.out.AtualizarUsuarioContaPort;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AtualizarUsuarioContaTest {
    @Test
    void delegatesTenantActorTargetAndUpdateAndReturnsSanitizedUser() {
        var port = mock(AtualizarUsuarioContaPort.class);
        var request = new AtualizacaoContaUsuario("Pessoa", "pessoa@example.test", "ENGENHEIRO", true, null, null);
        var expected = new UsuarioContaAtualizado(12L, 3L, "pessoa@example.test", "Pessoa", "ENGENHEIRO", true,
            false, 2L, false, 0, null, OffsetDateTime.parse("2026-12-10T12:00:00Z"));
        when(port.atualizar(3L, 44L, 12L, request)).thenReturn(expected);

        var result = new AtualizarUsuarioConta(port).executar(3L, 44L, 12L, request);

        assertEquals(expected, result);
        verify(port).atualizar(3L, 44L, 12L, request);
    }
}
