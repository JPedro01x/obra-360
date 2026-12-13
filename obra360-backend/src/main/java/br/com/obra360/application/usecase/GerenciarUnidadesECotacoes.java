package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.GestaoComplementarException;
import br.com.obra360.application.port.out.GestaoComplementarPort;
import java.math.BigDecimal;
import java.util.Set;

public class GerenciarUnidadesECotacoes {
    private static final Set<String> STATUS_UNIDADE = Set.of("DISPONIVEL", "RESERVADO", "VENDIDO");
    private final GestaoComplementarPort port;
    public GerenciarUnidadesECotacoes(GestaoComplementarPort port) { this.port = port; }

    public GestaoComplementarPort.Unidade criarUnidade(Long empresaId, Long projetoId, String codigo,
                                                         BigDecimal area, BigDecimal valor, Long autorId) {
        return port.criarUnidade(empresaId, projetoId, codigo.trim(), area, valor, autorId);
    }

    public GestaoComplementarPort.Unidade atualizarStatusUnidade(Long empresaId, Long unidadeId,
                                                                  String esperado, String novo, Long autorId) {
        if (!STATUS_UNIDADE.contains(esperado) || !STATUS_UNIDADE.contains(novo))
            throw new GestaoComplementarException(GestaoComplementarException.Codigo.INVALIDO, "Situação de venda inválida.");
        var result = port.atualizarStatusUnidade(empresaId, unidadeId, esperado, novo, autorId);
        if (result.resultado() == GestaoComplementarPort.ResultadoStatusUnidade.NAO_ENCONTRADO)
            throw new GestaoComplementarException(GestaoComplementarException.Codigo.NAO_ENCONTRADO, "Unidade não encontrada.");
        if (result.resultado() == GestaoComplementarPort.ResultadoStatusUnidade.SITUACAO_DIVERGENTE)
            throw new GestaoComplementarException(GestaoComplementarException.Codigo.CONFLITO, "A situação da unidade mudou. Atualize a consulta.");
        return result.unidade();
    }

    public GestaoComplementarPort.Cotacao criarCotacao(Long empresaId, Long fornecedorId, String codigo,
                                                         BigDecimal proposta, int prazoDias, Long autorId) {
        return port.criarCotacao(empresaId, fornecedorId, codigo.trim(), proposta, prazoDias, autorId);
    }
}
