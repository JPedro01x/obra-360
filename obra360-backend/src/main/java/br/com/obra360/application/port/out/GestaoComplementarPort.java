package br.com.obra360.application.port.out;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public interface GestaoComplementarPort {
    record Unidade(Long id, Long projetoObraId, Long reservaUsuarioId, String codigoUnidade,
                   BigDecimal areaPrivativaM2, BigDecimal valorTabela, String statusVenda,
                   String sistemaAmortizacao, String indiceCorrecao, OffsetDateTime dataCriacao) {}
    record Cotacao(Long id, Long empresaId, Long fornecedorB2bId, Long requisicaoCompraId,
                   String codigoCotacao, BigDecimal valorProposta, Integer prazoEntregaDias,
                   String statusCotacao, OffsetDateTime dataCriacao) {}
    enum ResultadoStatusUnidade { ATUALIZADO, NAO_ENCONTRADO, SITUACAO_DIVERGENTE }
    record AtualizacaoUnidade(ResultadoStatusUnidade resultado, Unidade unidade) {}

    Unidade criarUnidade(Long empresaId, Long projetoObraId, String codigo, BigDecimal area, BigDecimal valor, Long autorId);
    AtualizacaoUnidade atualizarStatusUnidade(Long empresaId, Long unidadeId, String esperado, String novo, Long autorId);
    Cotacao criarCotacao(Long empresaId, Long fornecedorId, String codigo, BigDecimal proposta,
                         int prazoDias, Long autorId);
}
