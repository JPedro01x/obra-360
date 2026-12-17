package br.com.obra360.application.port.out;

import br.com.obra360.application.model.MedicaoFisicaComando;
import br.com.obra360.application.model.MedicaoFisicaRegistro;

public interface MedicaoFisicaMutationPort {
    MedicaoFisicaRegistro criar(long empresaId, long usuarioId, MedicaoFisicaComando.Nova comando);
    MedicaoFisicaRegistro atualizar(long empresaId, long usuarioId, long medicaoId, MedicaoFisicaComando.Atualizacao comando);
    MedicaoFisicaRegistro aprovar(long empresaId, long usuarioId, long medicaoId);
    MedicaoFisicaRegistro liberar(long empresaId, long usuarioId, long medicaoId);
}
