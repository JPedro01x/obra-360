package br.com.obra360.application.usecase;

import br.com.obra360.application.model.DocumentoProjeto;
import br.com.obra360.application.port.out.DocumentosProjetoPort;

public class CadastrarDocumentoProjeto {
    private final DocumentosProjetoPort documentos;
    public CadastrarDocumentoProjeto(DocumentosProjetoPort documentos) { this.documentos = documentos; }
    public DocumentoProjeto executar(DocumentoProjeto documento) { return documentos.salvar(documento); }
}
