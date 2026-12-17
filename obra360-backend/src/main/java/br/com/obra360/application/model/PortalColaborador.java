package br.com.obra360.application.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;

public final class PortalColaborador {
    private PortalColaborador() {}

    public record Perfil(String nome, String matricula, String situacao, LocalDate admissao,
                         String departamento, String cargo, Integer jornadaSemanalMinutos) {}

    public record MarcacaoPonto(Long id, Long empresaId, OffsetDateTime criadoEm, long versao,
                                Long funcionarioId, LocalDate data, LocalTime entrada,
                                LocalTime saidaIntervalo, LocalTime retornoIntervalo, LocalTime saida,
                                Integer minutosTrabalhados, String observacao, String situacao) {}

    public record PaginaPonto(List<MarcacaoPonto> items, long total, int page, int size) {}

    public record FolhaResumo(Long id, String competencia, String situacao) {}

    public record Lancamento(String codigo, String descricao, String natureza, BigDecimal valor) {}

    public record Demonstrativo(String competencia, String situacao, BigDecimal proventos,
                                BigDecimal descontos, BigDecimal liquido, List<Lancamento> lancamentos) {}
}
