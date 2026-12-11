package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.DocumentoUploadInvalidoException;
import br.com.obra360.application.model.DocumentoProjeto;
import br.com.obra360.application.model.NovoDocumentoProjetoUpload;
import br.com.obra360.application.port.out.EnviarDocumentoProjetoPort;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;

public final class EnviarDocumentoProjeto {
    private static final int LIMITE_BYTES = 20 * 1024 * 1024;
    private final EnviarDocumentoProjetoPort documentos;

    public EnviarDocumentoProjeto(EnviarDocumentoProjetoPort documentos) {
        this.documentos = documentos;
    }

    public DocumentoProjeto executar(long empresaId, long usuarioAutorId, long projetoObraId,
        String titulo, String tipoDocumento, Long documentoAnteriorId, String nomeOriginal, byte[] conteudo)
        throws IOException {
        if (titulo == null || titulo.isBlank() || titulo.length() > 255
            || tipoDocumento == null || tipoDocumento.isBlank() || tipoDocumento.length() > 50
            || conteudo == null || conteudo.length == 0 || conteudo.length > LIMITE_BYTES) {
            throw new DocumentoUploadInvalidoException("Confira o documento (limite de 20 MB).");
        }

        String nomeSeguro = Optional.ofNullable(nomeOriginal).orElse("documento")
            .replaceAll("[\\p{Cntrl}\\\\/]", "_");
        if (nomeSeguro.length() > 255) {
            throw new DocumentoUploadInvalidoException("Confira o nome do arquivo.");
        }

        String tituloNormalizado = titulo.trim();
        String tipoNormalizado = tipoDocumento.trim();
        var comando = new NovoDocumentoProjetoUpload(projetoObraId, documentoAnteriorId,
            tituloNormalizado, tipoNormalizado, nomeSeguro, conteudo);
        return documentos.salvar(empresaId, usuarioAutorId, comando, sha256(conteudo));
    }

    private static String sha256(byte[] conteudo) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(conteudo));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 indisponível.", ex);
        }
    }
}
