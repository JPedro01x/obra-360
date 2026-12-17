package br.com.obra360.application.usecase;

import br.com.obra360.application.model.DocumentoRhResumo;
import br.com.obra360.application.port.out.AtualizarStatusDocumentoRhPort;

public final class AtualizarStatusDocumentoRh {
    private final AtualizarStatusDocumentoRhPort documents;

    public AtualizarStatusDocumentoRh(AtualizarStatusDocumentoRhPort documents) {
        this.documents = documents;
    }

    public DocumentoRhResumo executar(long empresaId, long usuarioAutorId, long documentoId,
                                      boolean arquivado, long versao) {
        if (empresaId < 1 || usuarioAutorId < 1 || documentoId < 1 || versao < 0) {
            throw new IllegalArgumentException("Identificadores de documento inválidos.");
        }
        return documents.atualizar(empresaId, usuarioAutorId, documentoId, arquivado, versao);
    }
}
