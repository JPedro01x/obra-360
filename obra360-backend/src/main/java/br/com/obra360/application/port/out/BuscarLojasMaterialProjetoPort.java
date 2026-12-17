package br.com.obra360.application.port.out;

import br.com.obra360.application.model.LojaMaterialProjeto;

import java.io.IOException;
import java.util.List;

public interface BuscarLojasMaterialProjetoPort {
    List<LojaMaterialProjeto> buscar(long empresaId, long projetoId, long materialId, String localidade)
        throws IOException, InterruptedException;
}
