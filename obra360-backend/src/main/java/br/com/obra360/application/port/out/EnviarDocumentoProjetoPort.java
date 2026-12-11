package br.com.obra360.application.port.out;

import br.com.obra360.application.model.DocumentoProjeto;
import br.com.obra360.application.model.NovoDocumentoProjetoUpload;
import java.io.IOException;

public interface EnviarDocumentoProjetoPort {
    DocumentoProjeto salvar(long empresaId, long usuarioAutorId, NovoDocumentoProjetoUpload comando,
        String hashSha256) throws IOException;
}
