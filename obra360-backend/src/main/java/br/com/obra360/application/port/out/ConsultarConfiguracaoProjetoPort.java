package br.com.obra360.application.port.out;

import br.com.obra360.application.model.ProjetoConfiguracaoResumo;

public interface ConsultarConfiguracaoProjetoPort {
    ProjetoConfiguracaoResumo consultar(long empresaId, long projetoId, boolean incluirModelos, boolean incluirClientes);
}
