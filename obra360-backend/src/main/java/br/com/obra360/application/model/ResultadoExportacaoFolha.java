package br.com.obra360.application.model;

import java.util.List;

public sealed interface ResultadoExportacaoFolha permits ResultadoExportacaoFolha.Valida,
    ResultadoExportacaoFolha.FolhaNaoEncontrada, ResultadoExportacaoFolha.FolhaNaoFechada,
    ResultadoExportacaoFolha.LimiteExcedido {
    record Valida(long folhaId, List<LancamentoExportacaoFolha> lancamentos) implements ResultadoExportacaoFolha {}
    record FolhaNaoEncontrada() implements ResultadoExportacaoFolha {}
    record FolhaNaoFechada() implements ResultadoExportacaoFolha {}
    record LimiteExcedido() implements ResultadoExportacaoFolha {}
}
