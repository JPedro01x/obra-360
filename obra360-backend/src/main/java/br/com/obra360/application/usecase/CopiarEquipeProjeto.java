package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.CopiarEquipeProjetoPort;

public final class CopiarEquipeProjeto {
    private final CopiarEquipeProjetoPort teams;

    public CopiarEquipeProjeto(CopiarEquipeProjetoPort teams) {
        this.teams = teams;
    }

    public void executar(long empresaId, long projetoDestinoId, long equipeOrigemId, long usuarioAutorId) {
        teams.copiar(empresaId, projetoDestinoId, equipeOrigemId, usuarioAutorId);
    }
}
