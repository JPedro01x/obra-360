package br.com.obra360.application.usecase;

import br.com.obra360.application.model.CredenciaisLogin;
import br.com.obra360.application.model.ResultadoLogin;
import br.com.obra360.application.port.out.AutenticarUsuarioPort;

public class AutenticarUsuario {
    private final AutenticarUsuarioPort autenticarUsuario;

    public AutenticarUsuario(AutenticarUsuarioPort autenticarUsuario) {
        this.autenticarUsuario = autenticarUsuario;
    }

    public ResultadoLogin executar(CredenciaisLogin credenciais) {
        return autenticarUsuario.autenticar(credenciais);
    }
}
