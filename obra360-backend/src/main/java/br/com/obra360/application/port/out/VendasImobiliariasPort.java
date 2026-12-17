package br.com.obra360.application.port.out;

import br.com.obra360.application.model.GarantiaPosVendaResumo;
import br.com.obra360.application.model.NovaGarantiaPosVenda;
import br.com.obra360.application.model.NovaUnidadeImobiliaria;
import br.com.obra360.application.model.UnidadeImobiliariaResumo;
import java.util.List;

public interface VendasImobiliariasPort {
    UnidadeImobiliariaResumo cadastrarUnidade(long empresaId, NovaUnidadeImobiliaria unidade);
    GarantiaPosVendaResumo abrirGarantia(long empresaId, NovaGarantiaPosVenda garantia);
    List<GarantiaPosVendaResumo> listarGarantias(long empresaId, long unidadeId);
}
