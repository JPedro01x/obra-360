package br.com.obra360.application.usecase;

import br.com.obra360.application.model.GarantiaPosVendaResumo;
import br.com.obra360.application.exception.EntradaInvalidaException;
import br.com.obra360.application.port.out.VendasImobiliariasPort;
import java.util.List;

public final class ListarGarantiasPosVenda {
    private final VendasImobiliariasPort vendas;
    public ListarGarantiasPosVenda(VendasImobiliariasPort vendas) { this.vendas = vendas; }

    public List<GarantiaPosVendaResumo> executar(long empresaId, long unidadeId) {
        if (empresaId <= 0 || unidadeId <= 0) throw new EntradaInvalidaException("Empresa e unidade devem ser válidas.");
        return vendas.listarGarantias(empresaId, unidadeId);
    }
}
