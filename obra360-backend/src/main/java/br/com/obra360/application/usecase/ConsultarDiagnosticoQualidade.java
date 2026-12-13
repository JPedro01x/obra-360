package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.DiagnosticoQualidadeException;
import br.com.obra360.application.port.out.DiagnosticoQualidadePort;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ConsultarDiagnosticoQualidade {
    public record Alerta(String codigo, long quantidade, String mensagem) {}
    public record Diagnostico(OffsetDateTime geradoEm, String ambienteDados, Map<String, Long> contagens,
                              Map<String, Long> perfisAtivos, List<Alerta> alertas,
                              boolean veracidadeComprovada, String escopo) {}
    private static final String ESCOPO = "Conferência estrutural do banco da empresa. Não comprova identidade cadastral, vínculos trabalhistas ou aceite humano da operação.";
    private final DiagnosticoQualidadePort port;

    public ConsultarDiagnosticoQualidade(DiagnosticoQualidadePort port) { this.port = port; }

    public Diagnostico executar(Long empresaId) {
        var data = port.consultar(empresaId).orElseThrow(() -> new DiagnosticoQualidadeException("Empresa não encontrada."));
        var alerts = new ArrayList<Alerta>();
        var counts = data.contagens();
        if ("HOMOLOGACAO".equals(data.ambienteDados())) alerts.add(alert("BASE_DE_TESTE", 1, "Base de homologação: os cadastros não representam fatos empresariais reais e não devem ser usados como produção."));
        if (counts.getOrDefault("obras", 0L) == 0) alerts.add(alert("SEM_OBRAS", 0, "Nenhuma obra cadastrada. A operação ainda não pode ser homologada com dados de uma obra."));
        if (counts.getOrDefault("usuarios", 0L) < 2) alerts.add(alert("USUARIOS_INSUFICIENTES", counts.getOrDefault("usuarios", 0L), "Cadastre os responsáveis e valide seus acessos; apenas o administrador não comprova os fluxos por perfil."));
        if (counts.getOrDefault("fornecedores", 0L) == 0) alerts.add(alert("SEM_FORNECEDORES", 0, "Catálogo de fornecedores vazio."));
        if (counts.getOrDefault("funcionarios", 0L) == 0) alerts.add(alert("SEM_FUNCIONARIOS", 0, "RH ainda sem funcionários cadastrados."));
        if (data.materiaisComObraInvalida() > 0) alerts.add(alert("MATERIAL_OBRA_INVALIDA", data.materiaisComObraInvalida(), "Materiais com vínculo de obra inconsistente. Corrija a origem antes de movimentar."));
        if (data.funcionariosComEstruturaInvalida() > 0) alerts.add(alert("RH_ESTRUTURA_INVALIDA", data.funcionariosComEstruturaInvalida(), "Funcionários com departamento/cargo incompatíveis."));
        if (data.materiaisSemCusto() > 0) alerts.add(alert("CUSTO_ZERO_REVISAR", data.materiaisSemCusto(), "Materiais com custo zero: confirme se o valor é intencional antes de avaliar custos de consumo."));
        String cnpj = data.cnpj();
        if (cnpj == null || cnpj.chars().distinct().count() == 1) alerts.add(alert("IDENTIFICACAO_EMPRESA_REVISAR", 1, "Identificador da empresa ausente ou de teste. Nenhuma consulta cadastral oficial foi realizada."));
        return new Diagnostico(OffsetDateTime.now(), data.ambienteDados(), counts, data.perfisAtivos(),
                List.copyOf(alerts), false, ESCOPO);
    }

    private Alerta alert(String code, long quantity, String message) { return new Alerta(code, quantity, message); }
}
