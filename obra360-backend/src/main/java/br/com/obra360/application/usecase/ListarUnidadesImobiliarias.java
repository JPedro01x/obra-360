package br.com.obra360.application.usecase;

import br.com.obra360.application.model.UnidadeImobiliariaResumo;
import br.com.obra360.application.exception.EntradaInvalidaException;
import br.com.obra360.application.port.out.UnidadeImobiliariaReadPort;
import java.util.List;

public final class ListarUnidadesImobiliarias {
    private final UnidadeImobiliariaReadPort unidades;

    public ListarUnidadesImobiliarias(UnidadeImobiliariaReadPort unidades) {
        this.unidades = unidades;
    }

    public List<UnidadeImobiliariaResumo> executar(long empresaId, long projetoId) {
        if (empresaId <= 0 || projetoId <= 0) throw new EntradaInvalidaException("Empresa e projeto devem ser válidos.");
        return unidades.listarPorProjeto(empresaId, projetoId);
    }
}
