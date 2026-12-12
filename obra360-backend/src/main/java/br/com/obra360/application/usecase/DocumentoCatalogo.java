package br.com.obra360.application.usecase;

import br.com.obra360.application.model.DocumentoProjeto;
import br.com.obra360.application.port.out.DocumentoCatalogoPort;
import java.util.List;

public record DocumentoCatalogo(DocumentoCatalogoPort documentos) {
    public List<DocumentoProjeto> listar() {
        return documentos.listar();
    }

    public List<DocumentoProjeto> listarPorProjeto(long projetoId) {
        return documentos.listarPorProjeto(projetoId);
    }

    public DocumentoProjeto cadastrar(DocumentoProjeto documento) {
        return documentos.cadastrar(documento);
    }
}
