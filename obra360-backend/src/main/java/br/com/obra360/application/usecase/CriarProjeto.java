package br.com.obra360.application.usecase;

import br.com.obra360.application.model.ProjetoCriado;
import br.com.obra360.application.model.ProjetoNovo;
import br.com.obra360.application.port.out.ProjetoCriacaoPort;
import br.com.obra360.application.exception.ProjetoInvalidoException;

import java.math.BigDecimal;
import java.util.Set;

public final class CriarProjeto {
    private static final Set<String> NOTIFICATION_PROFILES = Set.of(
            "SUPER_ADMIN", "GERENTE_OBRA", "ENGENHEIRO", "ARQUITETO", "MESTRE_OBRA", "ALMOXARIFE", "INCORPORADOR");

    private final ProjetoCriacaoPort projects;
    private final NotificacaoService notifications;

    public CriarProjeto(ProjetoCriacaoPort projects, NotificacaoService notifications) {
        this.projects = projects;
        this.notifications = notifications;
    }

    public ProjetoCriado executar(long empresaId, long actorId, ProjetoNovo input) {
        if (empresaId < 1 || actorId < 1 || input == null) throw new ProjetoInvalidoException("Dados do projeto inválidos.");
        if (input.nome() == null || input.nome().isBlank() || input.nome().trim().length() > 150
                || input.engenheiroResponsavelId() == null || input.engenheiroResponsavelId() < 1
                || !nonNegative(input.vgvEstimado()) || !positive(input.areaTotalM2())
                || input.dataInicio() == null || input.dataPrevisaoFim() == null
                || input.dataPrevisaoFim().isBefore(input.dataInicio())) {
            throw new ProjetoInvalidoException("Dados do projeto inválidos.");
        }

        ProjetoNovo normalized = new ProjetoNovo(input.nome().trim(), input.engenheiroResponsavelId(),
                input.vgvEstimado(), input.areaTotalM2(), input.dataInicio(), input.dataPrevisaoFim());
        ProjetoCriado created = projects.criar(empresaId, actorId, normalized);
        notifications.notifyProject(created.id(), actorId, "projeto:" + created.id() + ":criado",
                "Novo projeto criado: " + created.nome() + ".", NOTIFICATION_PROFILES);
        return created;
    }

    private static boolean nonNegative(BigDecimal amount) { return amount != null && amount.signum() >= 0; }
    private static boolean positive(BigDecimal amount) { return amount != null && amount.signum() > 0; }
}
