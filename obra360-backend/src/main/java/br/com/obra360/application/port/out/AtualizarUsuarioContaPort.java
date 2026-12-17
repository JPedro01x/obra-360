package br.com.obra360.application.port.out;

import br.com.obra360.application.model.AtualizacaoContaUsuario;
import br.com.obra360.application.model.UsuarioContaAtualizado;

public interface AtualizarUsuarioContaPort {
    UsuarioContaAtualizado atualizar(long empresaId, long atorId, long usuarioId, AtualizacaoContaUsuario atualizacao);
}
