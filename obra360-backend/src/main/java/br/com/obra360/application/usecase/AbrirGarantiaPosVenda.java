package br.com.obra360.application.usecase;

import br.com.obra360.application.model.GarantiaPosVendaResumo;
import br.com.obra360.application.model.NovaGarantiaPosVenda;
import br.com.obra360.application.exception.EntradaInvalidaException;
import br.com.obra360.application.port.out.VendasImobiliariasPort;

public final class AbrirGarantiaPosVenda {
    private final VendasImobiliariasPort vendas;
    public AbrirGarantiaPosVenda(VendasImobiliariasPort vendas) { this.vendas = vendas; }

    public GarantiaPosVendaResumo executar(long empresaId, NovaGarantiaPosVenda garantia) {
        if (empresaId <= 0 || garantia == null || garantia.unidadeImobiliariaId() == null || garantia.unidadeImobiliariaId() <= 0 ||
            garantia.usuarioClienteId() == null || garantia.usuarioClienteId() <= 0)
            throw new EntradaInvalidaException("Empresa, unidade e cliente devem ser informados.");
        if (garantia.descricaoDefeito() == null || garantia.descricaoDefeito().isBlank() ||
            garantia.categoriaDefeito() == null || garantia.categoriaDefeito().isBlank())
            throw new EntradaInvalidaException("Descrição e categoria do defeito são obrigatórias.");
        if (garantia.codigoChamado() != null && garantia.codigoChamado().length() > 30)
            throw new EntradaInvalidaException("Código do chamado excede o limite.");
        return vendas.abrirGarantia(empresaId, garantia);
    }
}
