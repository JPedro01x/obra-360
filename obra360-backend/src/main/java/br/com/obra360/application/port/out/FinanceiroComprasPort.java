package br.com.obra360.application.port.out;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Financial side effects required by the legacy purchase workflow. */
public interface FinanceiroComprasPort {
    void registrarContaPagar(Long empresaId, Long projetoId, String descricao, String fornecedor,
        BigDecimal valor, LocalDate vencimento, String origem, Long autorId);

    /** Returns false when the payable has already been partially or fully settled. */
    boolean cancelarContaPagar(Long empresaId, String origem, Long autorId);
}
