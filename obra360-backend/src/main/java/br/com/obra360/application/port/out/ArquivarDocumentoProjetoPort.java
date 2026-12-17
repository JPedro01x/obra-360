package br.com.obra360.application.port.out;

import br.com.obra360.application.model.DocumentoProjeto;

public interface ArquivarDocumentoProjetoPort {
    DocumentoProjeto buscar(long empresaId, long documentoId);
    void arquivar(long empresaId, long documentoId, String tituloConfirmado, long usuarioAutorId);
}
