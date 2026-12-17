package br.com.obra360.application.model;

import java.math.BigDecimal;

public record ResumoOperacionalWorkspace(
    long ordensAbertas,
    long ordensAtrasadas,
    long materiaisAbaixoMinimo,
    BigDecimal custoConsumido
) {}
