package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.ProjetoInvalidoException;
import br.com.obra360.application.model.ProjetoCriado;
import br.com.obra360.application.model.ProjetoNovo;
import br.com.obra360.application.port.out.ProjetoAtualizacaoPort;

import java.math.BigDecimal;
import java.util.Set;

public final class AtualizarProjeto {
    private static final Set<String> NOTIFICATION_PROFILES = Set.of("SUPER_ADMIN", "GERENTE_OBRA", "ENGENHEIRO");
    private final ProjetoAtualizacaoPort projects;
    private final NotificacaoService notifications;

    public AtualizarProjeto(ProjetoAtualizacaoPort projects, NotificacaoService notifications) {
        this.projects = projects;
        this.notifications = notifications;
    }

    public ProjetoCriado executar(long empresaId, long actorId, long projectId, ProjetoNovo input) {
        if (empresaId < 1 || actorId < 1 || projectId < 1 || input == null
                || input.nome() == null || input.nome().isBlank() || input.nome().trim().length() > 150
                || input.engenheiroResponsavelId() == null || input.engenheiroResponsavelId() < 1
                || !nonNegative(input.vgvEstimado()) || !positive(input.areaTotalM2())
                || input.dataInicio() == null || input.dataPrevisaoFim() == null
                || input.dataPrevisaoFim().isBefore(input.dataInicio())) {
            throw new ProjetoInvalidoException("Dados do projeto inválidos.");
        }

        ProjetoNovo normalized = new ProjetoNovo(input.nome().trim(), input.engenheiroResponsavelId(),
                input.vgvEstimado(), input.areaTotalM2(), input.dataInicio(), input.dataPrevisaoFim());
        var update = projects.atualizar(empresaId, actorId, projectId, normalized);
        Long previousEngineer = update.engenheiroAnteriorId();
        ProjetoCriado project = update.projeto();
        if (previousEngineer != null && !previousEngineer.equals(project.engenheiroResponsavelId())) {
            String event = "projeto:" + projectId + ":responsavel:" + previousEngineer + ":" + project.engenheiroResponsavelId();
            notifications.sendOnce(empresaId, previousEngineer, event + ":anterior",
                    "Sua responsabilidade pelo projeto " + project.nome() + " foi encerrada.");
            notifications.notifyProject(projectId, actorId, event + ":novo",
                    "Você foi definido como engenheiro responsável pelo projeto " + project.nome() + ".", NOTIFICATION_PROFILES);
        }
        return project;
    }

    private static boolean nonNegative(BigDecimal amount) { return amount != null && amount.signum() >= 0; }
    private static boolean positive(BigDecimal amount) { return amount != null && amount.signum() > 0; }
}
