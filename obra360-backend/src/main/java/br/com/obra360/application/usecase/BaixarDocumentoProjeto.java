package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.DocumentoOperacionalNaoEncontradoException;
import br.com.obra360.application.port.out.DocumentStoragePort;
import br.com.obra360.application.port.out.DocumentoOperacionalPort;
import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public record BaixarDocumentoProjeto(DocumentoOperacionalPort documentos, DocumentStoragePort storage) {
    public Arquivo executar(long empresaId, long id) throws IOException {
        var documento = documentos.buscar(empresaId, id)
            .orElseThrow(DocumentoOperacionalNaoEncontradoException::new);
        String chave = documento.urlArmazenamento();
        if (chave == null || !chave.matches("(s3:)?[0-9a-fA-F-]{36}")) {
            throw new DocumentoOperacionalNaoEncontradoException();
        }
        byte[] conteudo;
        try {
            conteudo = storage.read(chave);
        } catch (NoSuchFileException ex) {
            throw new DocumentoOperacionalNaoEncontradoException();
        }
        if (!sha256(conteudo).equalsIgnoreCase(documento.hashArquivoSha256())) {
            throw new IntegridadeDivergente();
        }
        return new Arquivo(documento.nomeArquivo(), conteudo);
    }

    private static String sha256(byte[] conteudo) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(conteudo));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 indisponível.", ex);
        }
    }

    public record Arquivo(String nome, byte[] conteudo) {}
    public static final class IntegridadeDivergente extends RuntimeException {}
}
