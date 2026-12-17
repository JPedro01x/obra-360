package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.AtribuicaoResponsaveisProjeto;
import br.com.obra360.application.port.out.AtribuirResponsaveisProjetoPort;
import br.com.obra360.application.port.out.ProjetoOperationalNotificationsPort;
import br.com.obra360.application.service.RhHistoricoService;
import br.com.obra360.domain.entity.EquipeTrabalhoEntity;
import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.entity.ProjetoObraEntity;
import br.com.obra360.domain.entity.RhFuncionarioEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Repository
public class AtribuirResponsaveisProjetoJpaAdapter implements AtribuirResponsaveisProjetoPort {
    private final EntityManager entityManager;
    private final RhHistoricoService rhHistory;
    private final ProjetoOperationalNotificationsPort notifications;

    public AtribuirResponsaveisProjetoJpaAdapter(EntityManager entityManager, RhHistoricoService rhHistory,
                                                  ProjetoOperationalNotificationsPort notifications) {
        this.entityManager = entityManager;
        this.rhHistory = rhHistory;
        this.notifications = notifications;
    }

    @Override
    @Transactional
    public int atribuir(long empresaId, long projetoId, long usuarioAutorId,
                        AtribuicaoResponsaveisProjeto atribuicao) {
        var project = entityManager.createQuery(
                        "select p from ProjetoObraEntity p where p.id=:id and p.empresaId=:tenant",
                        ProjetoObraEntity.class)
                .setParameter("id", projetoId).setParameter("tenant", empresaId).getResultList().stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Obra não encontrada nesta empresa."));
        if (atribuicao.equipeId() != null) {
            requireTeamInProject(atribuicao.equipeId(), projetoId);
        }

        var seen = new HashSet<Long>();
        int updated = 0;
        for (var assignment : atribuicao.funcionarios()) {
            if (!seen.add(assignment.funcionarioId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Funcionário repetido na lista.");
            }
            var employee = entityManager.find(RhFuncionarioEntity.class, assignment.funcionarioId(),
                    LockModeType.PESSIMISTIC_WRITE);
            if (employee == null || !Long.valueOf(empresaId).equals(employee.getEmpresaId())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Funcionário não encontrado nesta empresa.");
            }
            if (!"ATIVO".equals(employee.getSituacao())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Somente funcionários ativos podem ser vinculados.");
            }
            if (employee.getProjetoObraId() != null && !Long.valueOf(projetoId).equals(employee.getProjetoObraId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Funcionário já está alocado a outra obra; o RH precisa resolver a transferência.");
            }
            Long selectedTeamId = assignment.equipeId() != null ? assignment.equipeId() : atribuicao.equipeId();
            if (selectedTeamId != null) {
                requireTeamInProject(selectedTeamId, projetoId);
            }

            Long previousProjectId = employee.getProjetoObraId();
            Long previousTeamId = employee.getEquipeId();
            var before = rhHistory.snapshot(employee);
            employee.setProjetoObraId(projetoId);
            if (selectedTeamId != null) employee.setEquipeId(selectedTeamId);
            rhHistory.record(employee, before, usuarioAutorId, atribuicao.motivo());
            updated++;

            if (!Objects.equals(previousProjectId, employee.getProjetoObraId())
                    || !Objects.equals(previousTeamId, employee.getEquipeId())) {
                var team = employee.getEquipeId() == null ? null : entityManager.find(EquipeTrabalhoEntity.class, employee.getEquipeId());
                String teamLabel = team == null ? "" : " na equipe " + team.getNomeEquipe();
                String message = "Funcionário " + employee.getNome() + " vinculado" + teamLabel
                        + " ao projeto " + project.getNome() + ".";
                String eventKey = "rh:vinculo:" + employee.getId() + ":" + UUID.randomUUID();
                notifications.notifyProject(projetoId, usuarioAutorId, eventKey, message,
                        Set.of("SUPER_ADMIN", "RH", "GERENTE_OBRA", "ENGENHEIRO", "MESTRE_OBRA"));
                if (employee.getUsuarioId() != null && !employee.getUsuarioId().equals(usuarioAutorId)) {
                    notifications.sendOnce(employee.getUsuarioId(), eventKey + ":funcionario",
                            "Você foi vinculado" + teamLabel + " ao projeto " + project.getNome() + ".");
                }
            }
        }
        entityManager.persist(LogAuditoriaEntity.builder().empresaId(empresaId).usuarioId(usuarioAutorId)
                .acao("VINCULAR_RESPONSAVEIS_OBRA").entidadeAfetada("projeto_obra")
                .entidadeId(projetoId).build());
        return updated;
    }

    private void requireTeamInProject(long equipeId, long projetoId) {
        var team = entityManager.find(EquipeTrabalhoEntity.class, equipeId);
        if (team == null || !Long.valueOf(projetoId).equals(team.getProjetoObraId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A equipe precisa pertencer a esta obra.");
        }
    }
}
