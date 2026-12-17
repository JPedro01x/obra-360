package br.com.obra360.application.usecase;

import br.com.obra360.application.model.DocumentoProjeto;
import br.com.obra360.application.port.out.DocumentosProjetoPort;
import java.util.List;

public class ListarDocumentosProjetoPorObra {
    private final DocumentosProjetoPort documentos;
    public ListarDocumentosProjetoPorObra(DocumentosProjetoPort documentos) { this.documentos = documentos; }
    public List<DocumentoProjeto> executar(long projetoId) { return documentos.listarPorProjeto(projetoId); }
}
