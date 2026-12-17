package br.com.obra360.application.usecase;

import br.com.obra360.application.model.DocumentoProjeto;
import br.com.obra360.application.port.out.DocumentosProjetoPort;
import br.com.obra360.application.port.out.ArquivarDocumentoProjetoPort;
import br.com.obra360.application.port.out.BaixarDocumentoProjetoPort;
import org.junit.jupiter.api.Test;
import java.time.OffsetDateTime;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DocumentoProjetoUseCasesTest {
    private final DocumentosProjetoPort port = mock(DocumentosProjetoPort.class);

    @Test void listaTodosDelegaAoPortEDevolveModelosDeAplicacao() {
        var documentos = List.of(documento(1L, 10L));
        when(port.listarTodos()).thenReturn(documentos);
        assertEquals(documentos, new ListarDocumentosProjeto(port).executar());
    }

    @Test void listaPorProjetoDelegaIdentificadorAoPort() {
        var documentos = List.of(documento(2L, 20L));
        when(port.listarPorProjeto(20L)).thenReturn(documentos);
        assertEquals(documentos, new ListarDocumentosProjetoPorObra(port).executar(20L));
    }

    @Test void cadastrarDelegaModeloSemExporPersistencia() {
        var entrada = documento(null, 30L);
        var salvo = documento(3L, 30L);
        when(port.salvar(entrada)).thenReturn(salvo);
        assertEquals(salvo, new CadastrarDocumentoProjeto(port).executar(entrada));
    }

    @Test void arquivaDocumentoAposConfirmarOTitulo() {
        var archivePort = mock(ArquivarDocumentoProjetoPort.class);
        var documento = documento(4L, 40L);
        when(archivePort.buscar(7L, 4L)).thenReturn(documento);

        new ArquivarDocumentoProjeto(archivePort).executar(7L, 4L, "Memorial", 12L);

        org.mockito.Mockito.verify(archivePort).arquivar(7L, 4L, "Memorial", 12L);
    }

    @Test void documentoJaArquivadoNaoGeraNovaAuditoria() {
        var archivePort = mock(ArquivarDocumentoProjetoPort.class);
        var arquivado = new DocumentoProjeto(4L, 40L, "Memorial", "MEMORIAL_PDF", "memorial.pdf",
            "/documentos/memorial.pdf", "a".repeat(64), 1, OffsetDateTime.parse("2026-12-11T12:00:00Z"), true);
        when(archivePort.buscar(7L, 4L)).thenReturn(arquivado);

        new ArquivarDocumentoProjeto(archivePort).executar(7L, 4L, "Memorial", 12L);

        org.mockito.Mockito.verify(archivePort, org.mockito.Mockito.never()).arquivar(
            org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.anyLong(),
            org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyLong());
    }

    @Test void naoArquivaDocumentoComConfirmacaoDiferenteDoTitulo() {
        var archivePort = mock(ArquivarDocumentoProjetoPort.class);
        when(archivePort.buscar(7L, 4L)).thenReturn(documento(4L, 40L));

        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
            () -> new ArquivarDocumentoProjeto(archivePort).executar(7L, 4L, "Outro título", 12L));
        org.mockito.Mockito.verify(archivePort, org.mockito.Mockito.never()).arquivar(7L, 4L, "Outro título", 12L);
    }

    @Test void downloadDevolveConteudoSomenteQuandoHashConfere() throws Exception {
        var port = mock(BaixarDocumentoProjetoPort.class);
        byte[] content = "%PDF-real".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        String hash = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(content));
        when(port.buscar(7L, 4L)).thenReturn(new BaixarDocumentoProjetoPort.DocumentoParaDownload(
            "memorial.pdf", "f3a08e45-4a8d-4e86-8d44-26ae884fc8ce", hash));
        when(port.ler("f3a08e45-4a8d-4e86-8d44-26ae884fc8ce")).thenReturn(content);

        var arquivo = new BaixarDocumentoProjeto(port).executar(7L, 4L);

        assertEquals("memorial.pdf", arquivo.nomeArquivo());
        org.junit.jupiter.api.Assertions.assertArrayEquals(content, arquivo.conteudo());
    }

    @Test void downloadComHashDivergenteFalhaEArquivoNaoEEntregue() throws Exception {
        var port = mock(BaixarDocumentoProjetoPort.class);
        byte[] content = "%PDF-alterado".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        when(port.buscar(7L, 4L)).thenReturn(new BaixarDocumentoProjetoPort.DocumentoParaDownload(
            "memorial.pdf", "f3a08e45-4a8d-4e86-8d44-26ae884fc8ce", "a".repeat(64)));
        when(port.ler("f3a08e45-4a8d-4e86-8d44-26ae884fc8ce")).thenReturn(content);

        org.junit.jupiter.api.Assertions.assertThrows(br.com.obra360.application.exception.IntegridadeDocumentoDivergenteException.class,
            () -> new BaixarDocumentoProjeto(port).executar(7L, 4L));
    }

    @Test void chaveDeArquivoInvalidaNaoAcessaStorage() throws Exception {
        var port = mock(BaixarDocumentoProjetoPort.class);
        when(port.buscar(7L, 4L)).thenReturn(new BaixarDocumentoProjetoPort.DocumentoParaDownload(
            "memorial.pdf", "../arquivo", "a".repeat(64)));

        org.junit.jupiter.api.Assertions.assertThrows(br.com.obra360.application.exception.DocumentoArquivoIndisponivelException.class,
            () -> new BaixarDocumentoProjeto(port).executar(7L, 4L));
        org.mockito.Mockito.verify(port, org.mockito.Mockito.never()).ler(org.mockito.ArgumentMatchers.anyString());
    }

    private DocumentoProjeto documento(Long id, Long projetoId) {
        return new DocumentoProjeto(id, projetoId, "Memorial", "MEMORIAL_PDF", "memorial.pdf",
            "/documentos/memorial.pdf", "a".repeat(64), 1, OffsetDateTime.parse("2026-12-11T12:00:00Z"), false);
    }
}
