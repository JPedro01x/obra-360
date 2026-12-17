package br.com.obra360.application.usecase;

import br.com.obra360.application.model.NovaContaUsuario;
import br.com.obra360.application.model.UsuarioContaCriada;
import br.com.obra360.application.port.out.CriarContaUsuarioPort;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CriarContaUsuarioTest {
    @Test
    void validatesProfileAndPasswordBeforeCreatingTheAccount() {
        var port = mock(CriarContaUsuarioPort.class);
        var created = new UsuarioContaCriada(8L, 4L, "novo@example.test", "Novo usuário", "ENGENHEIRO",
            true, false, 0L, false, 0, null, OffsetDateTime.parse("2026-12-11T12:00:00Z"));
        var valid = new NovaContaUsuario("Novo usuário", "novo@example.test", "SenhaInicial@123", "ENGENHEIRO", true);
        when(port.criar(4L, 2L, valid)).thenReturn(created);
        var useCase = new CriarContaUsuario(port);

        assertEquals(Optional.of(created), useCase.executar(4L, 2L, valid));
        assertTrue(useCase.executar(4L, 2L,
            new NovaContaUsuario("Pessoa", "pessoa@example.test", "SenhaInicial@123", "ROOT", true)).isEmpty());
        assertTrue(useCase.executar(4L, 2L,
            new NovaContaUsuario("Pessoa", "pessoa@example.test", "curta", "ENGENHEIRO", true)).isEmpty());
        assertTrue(useCase.executar(4L, 2L,
            new NovaContaUsuario("Pessoa", "pessoa@example.test", "á".repeat(37), "ENGENHEIRO", true)).isEmpty());
        assertTrue(useCase.executar(4L, 2L,
            new NovaContaUsuario("Pessoa", "email-invalido", "SenhaInicial@123", "ENGENHEIRO", true)).isEmpty());
        verify(port, times(1)).criar(4L, 2L, valid);
    }
}
