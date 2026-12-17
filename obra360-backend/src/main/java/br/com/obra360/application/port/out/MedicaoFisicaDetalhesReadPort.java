package br.com.obra360.application.port.out;

import br.com.obra360.application.model.MedicaoFisicaAnexoResumo;
import br.com.obra360.application.model.MedicaoFisicaHistoricoEvento;

import java.util.List;
import java.util.Optional;

public interface MedicaoFisicaDetalhesReadPort {
    Optional<List<MedicaoFisicaHistoricoEvento>> historico(long empresaId, long medicaoId);
    Optional<List<MedicaoFisicaAnexoResumo>> anexos(long empresaId, long medicaoId);
}
