package br.com.obra360.application.port.out;

import br.com.obra360.application.model.ContratoServicoResumo;
import br.com.obra360.application.model.NovoContratoServico;
import java.util.List;

public interface ContratoServicoPort {
    List<ContratoServicoResumo> listarTodos(long empresaId);
    List<ContratoServicoResumo> listarPorProjeto(long empresaId, long projetoId);
    ContratoServicoResumo cadastrar(long empresaId, NovoContratoServico contrato);
}
