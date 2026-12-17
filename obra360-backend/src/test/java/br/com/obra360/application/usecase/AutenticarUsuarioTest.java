package br.com.obra360.application.usecase;

import br.com.obra360.application.model.CredenciaisLogin;
import br.com.obra360.application.model.ResultadoLogin;
import br.com.obra360.application.port.out.AutenticarUsuarioPort;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AutenticarUsuarioTest {
    @Test
    void delegatesLoginCommandAndReturnsAuthenticationOutcome() {
        var port = mock(AutenticarUsuarioPort.class);
        var request = new CredenciaisLogin("usuario@example.test", "secret", "ENGENHEIRO", "127.0.0.1");
        var expected = ResultadoLogin.falha();
        when(port.autenticar(request)).thenReturn(expected);

        var result = new AutenticarUsuario(port).executar(request);

        assertEquals(expected, result);
        verify(port).autenticar(request);
        assertFalse(request.toString().contains("secret"));
    }

    @Test
    void authenticationSessionNeverPrintsRawTokens() {
        var session = new br.com.obra360.application.model.SessaoLogin("access-secret", "refresh-secret",
            12L, 3L, "Pessoa", "pessoa@example.test", "ENGENHEIRO");

        assertFalse(session.toString().contains("access-secret"));
        assertFalse(session.toString().contains("refresh-secret"));
    }
}
