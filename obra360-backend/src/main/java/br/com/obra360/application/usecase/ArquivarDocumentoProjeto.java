package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.DocumentoOperacionalPort;

public record ArquivarDocumentoProjeto(DocumentoOperacionalPort documentos) {
    public DocumentoOperacionalPort.Arquivamento executar(long empresaId, long id, long autorId, String confirmacao) {
        return documentos.arquivar(empresaId, id, autorId, confirmacao);
    }
}
