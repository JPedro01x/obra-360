package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.AcessoNegadoException;
import br.com.obra360.application.exception.EmpresaWorkspaceNaoEncontradaException;
import br.com.obra360.application.model.WorkspaceSession;
import br.com.obra360.application.port.out.CurrentActorPort;
import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.WorkspaceSessionReadPort;

public final class ConsultarSessaoWorkspace {
    private final WorkspaceSessionReadPort sessions;
    private final CurrentTenantPort tenant;
    private final CurrentActorPort actor;

    public ConsultarSessaoWorkspace(WorkspaceSessionReadPort sessions, CurrentTenantPort tenant, CurrentActorPort actor) {
        this.sessions = sessions;
        this.tenant = tenant;
        this.actor = actor;
    }

    public WorkspaceSession executar() {
        Long empresaId = tenant.currentTenantId();
        var currentActor = actor.currentActor();
        if (empresaId == null || empresaId < 1 || currentActor == null || currentActor.userId() < 1)
            throw new AcessoNegadoException();
        return sessions.buscar(empresaId, currentActor.userId()).orElseThrow(EmpresaWorkspaceNaoEncontradaException::new);
    }
}
