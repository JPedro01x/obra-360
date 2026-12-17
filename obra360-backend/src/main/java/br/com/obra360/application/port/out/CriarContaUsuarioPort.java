package br.com.obra360.application.port.out;

import br.com.obra360.application.model.NovaContaUsuario;
import br.com.obra360.application.model.UsuarioContaCriada;

public interface CriarContaUsuarioPort {
    UsuarioContaCriada criar(long empresaId, long atorId, NovaContaUsuario conta);
}
