package br.com.obra360.application.port.out;

import br.com.obra360.application.model.CredenciaisLogin;
import br.com.obra360.application.model.ResultadoLogin;

public interface AutenticarUsuarioPort {
    ResultadoLogin autenticar(CredenciaisLogin credenciais);
}
