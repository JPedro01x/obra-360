package br.com.obra360.application.usecase;

import br.com.obra360.application.model.MedicaoFisicaAnexoResumo;
import br.com.obra360.application.model.MedicaoFisicaHistoricoEvento;
import br.com.obra360.application.port.out.MedicaoFisicaDetalhesReadPort;

import java.util.List;
import java.util.Optional;

public class ConsultarDetalhesMedicaoFisica {
    private final MedicaoFisicaDetalhesReadPort consultas;

    public ConsultarDetalhesMedicaoFisica(MedicaoFisicaDetalhesReadPort consultas) {
        this.consultas = consultas;
    }

    public Optional<List<MedicaoFisicaHistoricoEvento>> historico(long empresaId, long medicaoId) {
        validar(empresaId, medicaoId);
        return consultas.historico(empresaId, medicaoId);
    }

    public Optional<List<MedicaoFisicaAnexoResumo>> anexos(long empresaId, long medicaoId) {
        validar(empresaId, medicaoId);
        return consultas.anexos(empresaId, medicaoId);
    }

    private void validar(long empresaId, long medicaoId) {
        if (empresaId < 1 || medicaoId < 1) throw new IllegalArgumentException("Empresa e medição devem ser válidas.");
    }
}
