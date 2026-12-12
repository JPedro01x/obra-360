package br.com.obra360.application.port.out;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public interface EntradaEstoqueLegadaPort {
    record Entrada(String sku, String chaveNfe44Digitos, BigDecimal quantidade, BigDecimal valorTotal) {}
    record Movimentacao(Long id, Long itemEstoqueId, Long usuarioId, Long ordemServicoId, String chaveOperacao,
        String tipoMovimentacao, BigDecimal quantidade, BigDecimal valorTotal, String chaveNfe44Digitos,
        Void documentoNfe, OffsetDateTime dataMovimentacao) {}

    Movimentacao registrar(Long empresaId, Long usuarioId, Entrada entrada);
}
