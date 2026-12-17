package br.com.obra360.application.usecase;

import br.com.obra360.application.model.ArquivoExportacaoFolha;
import br.com.obra360.application.model.LancamentoExportacaoFolha;
import br.com.obra360.application.model.ResultadoExportacaoFolha;
import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.PreparacaoTrabalhistaPort;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

public final class ExportarFolhaParaContabilidade {
    private final PreparacaoTrabalhistaPort port;
    private final CurrentTenantPort tenant;
    public ExportarFolhaParaContabilidade(PreparacaoTrabalhistaPort port, CurrentTenantPort tenant) {
        this.port = port; this.tenant = tenant;
    }

    public ArquivoExportacaoFolha executar(long folhaId, long actorId) {
        ResultadoExportacaoFolha resultado = port.carregarExportacao(tenant.currentTenantId(), folhaId, actorId);
        if (resultado instanceof ResultadoExportacaoFolha.FolhaNaoEncontrada)
            throw new PreparacaoTrabalhistaException(PreparacaoTrabalhistaException.Motivo.FOLHA_NAO_ENCONTRADA);
        if (resultado instanceof ResultadoExportacaoFolha.FolhaNaoFechada)
            throw new PreparacaoTrabalhistaException(PreparacaoTrabalhistaException.Motivo.FOLHA_NAO_FECHADA);
        if (resultado instanceof ResultadoExportacaoFolha.LimiteExcedido)
            throw new PreparacaoTrabalhistaException(PreparacaoTrabalhistaException.Motivo.LIMITE_EXCEDIDO);
        var exportacao = (ResultadoExportacaoFolha.Valida) resultado;
        StringBuilder csv = new StringBuilder("\uFEFFmatricula;nome;competencia;codigo;descricao;natureza;valor\r\n");
        for (LancamentoExportacaoFolha lancamento : exportacao.lancamentos()) {
            String[] valores = {lancamento.matricula(), lancamento.nome(), lancamento.competencia(), lancamento.codigo(),
                lancamento.descricao(), lancamento.natureza(), Objects.toString(lancamento.valor(), "")};
            for (int index = 0; index < valores.length; index++) {
                if (index > 0) csv.append(';');
                String value = Objects.toString(valores[index], "");
                String stripped = value.stripLeading();
                if (index < 6 && !stripped.isEmpty() && "=+-@".indexOf(stripped.charAt(0)) >= 0) value = "'" + value;
                csv.append('"').append(value.replace("\"", "\"\"")).append('"');
            }
            csv.append("\r\n");
        }
        return new ArquivoExportacaoFolha("folha-contabilidade-" + exportacao.folhaId() + ".csv",
            csv.toString().getBytes(StandardCharsets.UTF_8));
    }
}
