package br.com.obra360.application.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class MedicaoFisicaComando {
    private MedicaoFisicaComando() {}

    public record Nova(long projetoObraId, long etapaCronogramaId, LocalDate competencia, String descricao,
                       BigDecimal quantidade, String unidade, BigDecimal percentualMedido, BigDecimal valorMedido) {}

    public record Atualizacao(String descricao, BigDecimal quantidade, String unidade,
                              BigDecimal percentualMedido, BigDecimal valorMedido) {}
}
