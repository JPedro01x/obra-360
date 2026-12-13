package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.PreparacaoTrabalhistaException;
import br.com.obra360.application.port.out.PreparacaoTrabalhistaPort;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class PrepararExportacaoTrabalhista {
    public record Preparacao(boolean calculosLegaisAtivos, boolean envioEsocialAtivo,
                             long funcionariosAtivos, List<String> preRequisitos, String observacao) {}
    public record Arquivo(byte[] conteudo, String nome, String tipoConteudo) {}
    private static final int MAX_LANCAMENTOS = 10_000;
    private static final Set<String> SITUACOES_EXPORTAVEIS = Set.of("FECHADA", "PAGA");
    private final PreparacaoTrabalhistaPort port;

    public PrepararExportacaoTrabalhista(PreparacaoTrabalhistaPort port) { this.port = port; }

    public Preparacao consultar(Long empresaId) {
        return new Preparacao(false, false, port.contarFuncionariosAtivos(empresaId),
                List.of("Responsável contábil e convenção coletiva definidos",
                        "Tabelas e incidências da competência validadas pelo contador",
                        "Certificado digital e procurações configurados no ambiente privado",
                        "Homologação do leiaute, assinatura e retorno dos eventos"),
                "A folha atual registra lançamentos administrativos. A exportação é um arquivo de conferência para a contabilidade; não é um evento oficial do eSocial.");
    }

    public Arquivo exportar(Long empresaId, Long folhaId, String confirmacao, Long usuarioId) {
        if (!"EXPORTAR".equals(confirmacao))
            throw new PreparacaoTrabalhistaException(PreparacaoTrabalhistaException.Codigo.INVALIDO, "Confirme a exportação da folha.");
        var status = port.situacaoFolha(empresaId, folhaId)
                .orElseThrow(() -> new PreparacaoTrabalhistaException(PreparacaoTrabalhistaException.Codigo.NAO_ENCONTRADA, "Folha não encontrada."));
        if (!SITUACOES_EXPORTAVEIS.contains(status))
            throw new PreparacaoTrabalhistaException(PreparacaoTrabalhistaException.Codigo.CONFLITO, "Feche e confira a folha antes de exportar para a contabilidade.");
        var rows = port.listarLancamentos(empresaId, folhaId, MAX_LANCAMENTOS + 1);
        if (rows.size() > MAX_LANCAMENTOS)
            throw new PreparacaoTrabalhistaException(PreparacaoTrabalhistaException.Codigo.LIMITE_EXCEDIDO, "Acima de 10 mil lançamentos, solicite exportação assistida.");
        StringBuilder csv = new StringBuilder("\uFEFFmatricula;nome;competencia;codigo;descricao;natureza;valor\r\n");
        for (var row : rows) {
            String[] values = {row.matricula(), row.nome(), row.competencia(), row.codigo(),
                    row.descricao(), row.natureza(), Objects.toString(row.valor(), "")};
            for (int i = 0; i < values.length; i++) {
                if (i > 0) csv.append(';');
                appendCell(csv, values[i], i < 6);
            }
            csv.append("\r\n");
        }
        port.registrarExportacao(folhaId, usuarioId);
        return new Arquivo(csv.toString().getBytes(StandardCharsets.UTF_8), "folha-contabilidade-" + folhaId + ".csv", "text/csv;charset=UTF-8");
    }

    private void appendCell(StringBuilder csv, String value, boolean protectFormula) {
        String safe = Objects.toString(value, "");
        String stripped = safe.stripLeading();
        if (protectFormula && !stripped.isEmpty() && "=+-@".indexOf(stripped.charAt(0)) >= 0) safe = "'" + safe;
        csv.append('"').append(safe.replace("\"", "\"\"")).append('"');
    }
}
