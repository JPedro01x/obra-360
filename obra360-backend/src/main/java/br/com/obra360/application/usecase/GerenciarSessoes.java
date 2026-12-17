package br.com.obra360.application.usecase;

import br.com.obra360.application.model.SessaoUsuarioResumo;
import br.com.obra360.application.port.out.GerenciarSessoesPort;

import java.util.List;

public class GerenciarSessoes {
    private final GerenciarSessoesPort sessoes;

    public GerenciarSessoes(GerenciarSessoesPort sessoes) {
        this.sessoes = sessoes;
    }

    public List<SessaoUsuarioResumo> listar(long usuarioId, String sessaoAtualId) {
        return sessoes.listar(usuarioId, sessaoAtualId);
    }

    public boolean revogar(long usuarioId, String sessaoId) {
        return sessoes.revogar(usuarioId, sessaoId);
    }

    public boolean encerrar(long usuarioId, String sessaoAtualId) {
        return sessoes.encerrar(usuarioId, sessaoAtualId);
    }

    public void revogarTodas(long usuarioId) {
        sessoes.revogarTodas(usuarioId);
    }
}
