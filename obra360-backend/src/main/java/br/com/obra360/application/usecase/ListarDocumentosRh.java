package br.com.obra360.application.usecase;

import br.com.obra360.application.model.PaginaDocumentosRh;
import br.com.obra360.application.port.out.ListarDocumentosRhPort;

public final class ListarDocumentosRh {
    private final ListarDocumentosRhPort documents;

    public ListarDocumentosRh(ListarDocumentosRhPort documents) {
        this.documents = documents;
    }

    public PaginaDocumentosRh executar(long empresaId, long usuarioAutorId, Long funcionarioId,
                                       int page, int size, boolean incluirArquivados) {
        if (empresaId < 1 || usuarioAutorId < 1 || (funcionarioId != null && funcionarioId < 1)) {
            throw new IllegalArgumentException("Identificadores da consulta de documentos inválidos.");
        }
        return documents.listar(empresaId, usuarioAutorId, funcionarioId, page, size, incluirArquivados);
    }
}
