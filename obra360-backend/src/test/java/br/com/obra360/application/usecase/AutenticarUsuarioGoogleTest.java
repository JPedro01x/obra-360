package br.com.obra360.application.usecase;

import br.com.obra360.application.model.IdentidadeGoogleVerificada;
import br.com.obra360.application.port.out.AutenticarGooglePort;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class AutenticarUsuarioGoogleTest {
    @Test
    void delegatesVerifiedIdentityToGoogleLoginPort() {
        AutenticarGooglePort port = mock(AutenticarGooglePort.class);
        AutenticarUsuarioGoogle useCase = new AutenticarUsuarioGoogle(port);
        IdentidadeGoogleVerificada identity = new IdentidadeGoogleVerificada("subject-1", "user@example.com");
        when(port.autenticar(identity)).thenReturn("jwt-token");

        assertEquals("jwt-token", useCase.executar(identity));
        verify(port).autenticar(identity);
    }
}
