package br.com.obra360.application.port.out;

import br.com.obra360.application.model.ResumoFinanceiroProjeto;

public interface ConsultarResumoFinanceiroProjetoPort {
    ResumoFinanceiroProjeto consultar(long empresaId, long projetoId);
}
