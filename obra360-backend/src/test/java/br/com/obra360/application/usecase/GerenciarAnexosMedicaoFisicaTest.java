package br.com.obra360.application.usecase;

import br.com.obra360.application.model.MedicaoFisicaAnexoResumo;
import br.com.obra360.application.port.out.MedicaoFisicaAnexoPort;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class GerenciarAnexosMedicaoFisicaTest {
    @Test void validatesPdfSignatureAndDelegatesTenantScopedPersistence() {
        var port = mock(MedicaoFisicaAnexoPort.class);
        var useCase = new GerenciarAnexosMedicaoFisica(port);
        byte[] content = "%PDF-1.7\nplanta".getBytes(StandardCharsets.UTF_8);
        var expected = new MedicaoFisicaAnexoResumo(8, "planta.pdf", "application/pdf", content.length,
            "hash", 2, "2026-12-11T10:00:00Z");
        when(port.anexar(eq(1L), eq(2L), eq(3L), eq("planta.pdf"), eq("application/pdf"),
            argThat(bytes -> Arrays.equals(bytes, content)), anyString())).thenReturn(expected);

        var result = useCase.anexar(1L, 2L, 3L, "planta.pdf", "application/pdf", content);

        assertEquals(expected, result);
        verify(port).anexar(eq(1L), eq(2L), eq(3L), eq("planta.pdf"), eq("application/pdf"),
            argThat(bytes -> Arrays.equals(bytes, content)), matches("[0-9a-f]{64}"));
    }

    @Test void rejectsSpoofedMimeAndInvalidIdentityBeforePersistence() {
        var port = mock(MedicaoFisicaAnexoPort.class);
        var useCase = new GerenciarAnexosMedicaoFisica(port);
        byte[] content = "not a pdf".getBytes(StandardCharsets.UTF_8);

        assertThrows(IllegalArgumentException.class, () -> useCase.anexar(1, 2, 3, "planta.pdf", "application/pdf", content));
        assertThrows(IllegalArgumentException.class, () -> useCase.anexar(0, 2, 3, "planta.pdf", "application/pdf", content));
        verifyNoInteractions(port);
    }
}
