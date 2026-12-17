package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.DocumentoArquivoIndisponivelException;
import br.com.obra360.application.exception.DocumentoOperacionalNaoEncontradoException;
import br.com.obra360.application.exception.IntegridadeDocumentoDivergenteException;
import br.com.obra360.application.model.ArquivoDocumentoProjeto;
import br.com.obra360.application.port.out.BaixarDocumentoProjetoPort;
import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class BaixarDocumentoProjeto {
    private final BaixarDocumentoProjetoPort documentos;

    public BaixarDocumentoProjeto(BaixarDocumentoProjetoPort documentos) {
        this.documentos = documentos;
    }

    public ArquivoDocumentoProjeto executar(long empresaId, long documentoId) throws IOException {
        var documento = documentos.buscar(empresaId, documentoId);
        if (documento.chave() == null || !documento.chave().matches("(s3:)?[0-9a-fA-F-]{36}")) {
            throw new DocumentoArquivoIndisponivelException();
        }

        byte[] conteudo;
        try {
            conteudo = documentos.ler(documento.chave());
        } catch (NoSuchFileException ex) {
            throw new DocumentoArquivoIndisponivelException();
        }
        String hashReal = sha256(conteudo);
        if (documento.hashSha256() == null || !hashReal.equalsIgnoreCase(documento.hashSha256())) {
            throw new IntegridadeDocumentoDivergenteException();
        }
        return new ArquivoDocumentoProjeto(documento.nomeArquivo(), conteudo);
    }

    private static String sha256(byte[] conteudo) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(conteudo));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 indisponível.", ex);
        }
    }
}
