package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.ConfirmacaoDocumentoInvalidaException;
import br.com.obra360.application.model.DocumentoProjeto;
import br.com.obra360.application.port.out.ArquivarDocumentoProjetoPort;

public final class ArquivarDocumentoProjeto {
    private final ArquivarDocumentoProjetoPort documentos;

    public ArquivarDocumentoProjeto(ArquivarDocumentoProjetoPort documentos) {
        this.documentos = documentos;
    }

    public void executar(long empresaId, long documentoId, String confirmacao, long usuarioAutorId) {
        DocumentoProjeto documento = documentos.buscar(empresaId, documentoId);
        if (confirmacao == null || !confirmacao.equals(documento.titulo())) {
            throw new ConfirmacaoDocumentoInvalidaException();
        }
        if (!documento.arquivado()) {
            documentos.arquivar(empresaId, documentoId, confirmacao, usuarioAutorId);
        }
    }
}
