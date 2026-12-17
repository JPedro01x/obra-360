package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.ResolverCepProjetoPort;

public class ResolverCepProjeto {
    private final ResolverCepProjetoPort resolverCep;

    public ResolverCepProjeto(ResolverCepProjetoPort resolverCep) {
        this.resolverCep = resolverCep;
    }

    public String executar(long empresaId, long projetoId, String cep) {
        return resolverCep.resolver(empresaId, projetoId, cep);
    }
}
