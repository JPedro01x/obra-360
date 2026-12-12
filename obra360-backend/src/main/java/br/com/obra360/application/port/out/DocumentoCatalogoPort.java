package br.com.obra360.application.port.out;

import br.com.obra360.application.model.DocumentoProjeto;
import java.util.List;

public interface DocumentoCatalogoPort {
    List<DocumentoProjeto> listar();
    List<DocumentoProjeto> listarPorProjeto(long projetoId);
    DocumentoProjeto cadastrar(DocumentoProjeto documento);
}
