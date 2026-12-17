package br.com.obra360.application.port.out;

import java.io.IOException;

public interface BaixarDocumentoProjetoPort {
    DocumentoParaDownload buscar(long empresaId, long documentoId);
    byte[] ler(String chave) throws IOException;

    record DocumentoParaDownload(String nomeArquivo, String chave, String hashSha256) {}
}
