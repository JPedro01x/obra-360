package br.com.obra360.application.port.out;

import br.com.obra360.application.model.UnidadeImobiliariaResumo;
import java.util.List;

public interface UnidadeImobiliariaReadPort {
    List<UnidadeImobiliariaResumo> listarPorProjeto(long empresaId, long projetoId);
}
