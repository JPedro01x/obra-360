package br.com.obra360.application.usecase;

import br.com.obra360.application.model.StatusPreparacaoTrabalhista;
import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.PreparacaoTrabalhistaPort;
import java.util.List;

public final class ConsultarPreparacaoTrabalhista {
    private static final List<String> PREREQUISITOS = List.of(
        "Responsável contábil e convenção coletiva definidos",
        "Tabelas e incidências da competência validadas pelo contador",
        "Certificado digital e procurações configurados no ambiente privado",
        "Homologação do leiaute, assinatura e retorno dos eventos");
    private static final String OBSERVACAO = "A folha atual registra lançamentos administrativos. A exportação é um arquivo de conferência para a contabilidade; não é um evento oficial do eSocial.";
    private final PreparacaoTrabalhistaPort port;
    private final CurrentTenantPort tenant;
    public ConsultarPreparacaoTrabalhista(PreparacaoTrabalhistaPort port, CurrentTenantPort tenant) {
        this.port = port; this.tenant = tenant;
    }
    public StatusPreparacaoTrabalhista executar() {
        return new StatusPreparacaoTrabalhista(false, false, port.contarFuncionariosAtivos(tenant.currentTenantId()), PREREQUISITOS, OBSERVACAO);
    }
}
