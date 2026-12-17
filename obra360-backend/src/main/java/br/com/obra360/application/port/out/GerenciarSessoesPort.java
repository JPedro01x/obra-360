package br.com.obra360.application.port.out;

import br.com.obra360.application.model.SessaoUsuarioResumo;

import java.util.List;

public interface GerenciarSessoesPort {
    List<SessaoUsuarioResumo> listar(long usuarioId, String sessaoAtualId);
    boolean revogar(long usuarioId, String sessaoId);
    boolean encerrar(long usuarioId, String sessaoAtualId);
    void revogarTodas(long usuarioId);
}
