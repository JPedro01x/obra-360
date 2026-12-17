package br.com.obra360.application.usecase;

import br.com.obra360.application.model.NovaUnidadeImobiliaria;
import br.com.obra360.application.model.UnidadeImobiliariaResumo;
import br.com.obra360.application.exception.EntradaInvalidaException;
import br.com.obra360.application.port.out.VendasImobiliariasPort;

public final class CadastrarUnidadeImobiliaria {
    private final VendasImobiliariasPort vendas;
    public CadastrarUnidadeImobiliaria(VendasImobiliariasPort vendas) { this.vendas = vendas; }

    public UnidadeImobiliariaResumo executar(long empresaId, NovaUnidadeImobiliaria unidade) {
        if (empresaId <= 0 || unidade == null || unidade.projetoObraId() == null || unidade.projetoObraId() <= 0)
            throw new EntradaInvalidaException("Empresa e projeto devem ser informados.");
        if (unidade.codigoUnidade() == null || unidade.codigoUnidade().isBlank() || unidade.codigoUnidade().length() > 30)
            throw new EntradaInvalidaException("Código da unidade inválido.");
        if (unidade.areaPrivativaM2() == null || unidade.areaPrivativaM2().signum() <= 0 ||
            unidade.valorTabela() == null || unidade.valorTabela().signum() < 0)
            throw new EntradaInvalidaException("Área e valor da unidade são inválidos.");
        return vendas.cadastrarUnidade(empresaId, unidade);
    }
}
