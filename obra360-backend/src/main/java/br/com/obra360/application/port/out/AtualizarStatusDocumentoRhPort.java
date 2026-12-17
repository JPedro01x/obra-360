package br.com.obra360.application.port.out;

import br.com.obra360.application.model.DocumentoRhResumo;

public interface AtualizarStatusDocumentoRhPort {
    DocumentoRhResumo atualizar(long empresaId, long usuarioAutorId, long documentoId, boolean arquivado, long versao);
}
