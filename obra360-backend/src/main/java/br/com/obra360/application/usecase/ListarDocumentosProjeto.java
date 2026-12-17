package br.com.obra360.application.usecase;

import br.com.obra360.application.model.DocumentoProjeto;
import br.com.obra360.application.port.out.DocumentosProjetoPort;
import java.util.List;

public class ListarDocumentosProjeto {
    private final DocumentosProjetoPort documentos;
    public ListarDocumentosProjeto(DocumentosProjetoPort documentos) { this.documentos = documentos; }
    public List<DocumentoProjeto> executar() { return documentos.listarTodos(); }
}
