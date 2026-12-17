package br.com.obra360.application.port.out;

import br.com.obra360.application.model.DocumentoProjeto;
import java.util.List;

public interface DocumentosProjetoPort {
    List<DocumentoProjeto> listarTodos();
    List<DocumentoProjeto> listarPorProjeto(long projetoId);
    DocumentoProjeto salvar(DocumentoProjeto documento);
}
