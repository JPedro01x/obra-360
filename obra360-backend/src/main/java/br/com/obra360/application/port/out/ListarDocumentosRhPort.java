package br.com.obra360.application.port.out;

import br.com.obra360.application.model.PaginaDocumentosRh;

public interface ListarDocumentosRhPort {
    PaginaDocumentosRh listar(long empresaId, long usuarioAutorId, Long funcionarioId,
                              int page, int size, boolean incluirArquivados);
}
