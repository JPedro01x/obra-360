package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.DocumentoUploadInvalidoException;
import br.com.obra360.application.model.DocumentoProjeto;
import br.com.obra360.application.model.NovoDocumentoProjetoUpload;
import br.com.obra360.application.port.out.EnviarDocumentoProjetoPort;
import org.junit.jupiter.api.Test;
import java.time.OffsetDateTime;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class EnviarDocumentoProjetoTest {
    private final EnviarDocumentoProjetoPort port = mock(EnviarDocumentoProjetoPort.class);
    private final EnviarDocumentoProjeto useCase = new EnviarDocumentoProjeto(port);

    @Test void validaEPreparaUploadAntesDeChamarPorta() throws Exception {
        byte[] bytes = "%PDF-test".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        var saved = new DocumentoProjeto(9L, 31L, "Planta", " PDF ", "planta.pdf", "uuid", "a".repeat(64),
            1, OffsetDateTime.parse("2026-12-11T12:00:00Z"), false);
        when(port.salvar(eq(7L), eq(12L), any(NovoDocumentoProjetoUpload.class), anyString())).thenReturn(saved);

        var result = useCase.executar(7L, 12L, 31L, " Planta ", " PDF ", null,
            "../planta\n.pdf", bytes);

        assertEquals(saved, result);
        var captor = org.mockito.ArgumentCaptor.forClass(NovoDocumentoProjetoUpload.class);
        verify(port).salvar(eq(7L), eq(12L), captor.capture(), anyString());
        assertEquals("Planta", captor.getValue().titulo());
        assertEquals("PDF", captor.getValue().tipoDocumento());
        assertEquals(".._planta_.pdf", captor.getValue().nomeArquivo());
        var expectedHash = java.util.HexFormat.of().formatHex(
            java.security.MessageDigest.getInstance("SHA-256").digest(bytes));
        verify(port).salvar(eq(7L), eq(12L), any(NovoDocumentoProjetoUpload.class), eq(expectedHash));
    }

    @Test void rejeitaArquivoVazioAntesDeAcessarPorta() {
        assertThrows(DocumentoUploadInvalidoException.class,
            () -> useCase.executar(7L, 12L, 31L, "Planta", "PDF", null, "planta.pdf", new byte[0]));
        verifyNoInteractions(port);
    }

    @Test void rejeitaArquivoAcimaDeVinteMegabytes() {
        assertThrows(DocumentoUploadInvalidoException.class,
            () -> useCase.executar(7L, 12L, 31L, "Planta", "PDF", null, "planta.pdf", new byte[20 * 1024 * 1024 + 1]));
        verifyNoInteractions(port);
    }

    @Test void rejeitaTituloEArquivoForaDosLimites() {
        assertThrows(DocumentoUploadInvalidoException.class,
            () -> useCase.executar(7L, 12L, 31L, " ", "PDF", null, "planta.pdf", new byte[] {1}));
        assertThrows(DocumentoUploadInvalidoException.class,
            () -> useCase.executar(7L, 12L, 31L, "Planta", "PDF", null, "x".repeat(256), new byte[] {1}));
        verifyNoInteractions(port);
    }
}
