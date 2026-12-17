package br.com.obra360.application.usecase;

import br.com.obra360.application.model.AtualizacaoContaUsuario;
import br.com.obra360.application.model.UsuarioContaAtualizado;
import br.com.obra360.application.port.out.AtualizarUsuarioContaPort;

public class AtualizarUsuarioConta {
    private final AtualizarUsuarioContaPort atualizarUsuario;

    public AtualizarUsuarioConta(AtualizarUsuarioContaPort atualizarUsuario) {
        this.atualizarUsuario = atualizarUsuario;
    }

    public UsuarioContaAtualizado executar(long empresaId, long atorId, long usuarioId, AtualizacaoContaUsuario atualizacao) {
        return atualizarUsuario.atualizar(empresaId, atorId, usuarioId, atualizacao);
    }
}
