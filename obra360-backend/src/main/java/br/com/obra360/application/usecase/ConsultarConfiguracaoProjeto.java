package br.com.obra360.application.usecase;

import br.com.obra360.application.model.ProjetoConfiguracaoResumo;
import br.com.obra360.application.port.out.ConsultarConfiguracaoProjetoPort;

public class ConsultarConfiguracaoProjeto {
    private final ConsultarConfiguracaoProjetoPort configuracao;

    public ConsultarConfiguracaoProjeto(ConsultarConfiguracaoProjetoPort configuracao) {
        this.configuracao = configuracao;
    }

    public ProjetoConfiguracaoResumo executar(long empresaId, long projetoId, boolean incluirModelos, boolean incluirClientes) {
        return configuracao.consultar(empresaId, projetoId, incluirModelos, incluirClientes);
    }
}
