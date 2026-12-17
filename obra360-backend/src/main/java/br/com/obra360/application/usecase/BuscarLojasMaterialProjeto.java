package br.com.obra360.application.usecase;

import br.com.obra360.application.model.LojaMaterialProjeto;
import br.com.obra360.application.port.out.BuscarLojasMaterialProjetoPort;

import java.io.IOException;
import java.util.List;

public class BuscarLojasMaterialProjeto {
    private final BuscarLojasMaterialProjetoPort lojas;

    public BuscarLojasMaterialProjeto(BuscarLojasMaterialProjetoPort lojas) {
        this.lojas = lojas;
    }

    public List<LojaMaterialProjeto> executar(long empresaId, long projetoId, long materialId, String localidade)
        throws IOException, InterruptedException {
        return lojas.buscar(empresaId, projetoId, materialId, localidade);
    }
}
