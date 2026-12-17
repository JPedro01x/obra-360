package br.com.obra360.application.usecase;

import br.com.obra360.application.model.IdentidadeGoogleVerificada;
import br.com.obra360.application.port.out.AutenticarGooglePort;

public class AutenticarUsuarioGoogle {
    private final AutenticarGooglePort autenticacao;

    public AutenticarUsuarioGoogle(AutenticarGooglePort autenticacao) {
        this.autenticacao = autenticacao;
    }

    public String executar(IdentidadeGoogleVerificada identidade) {
        return autenticacao.autenticar(identidade);
    }
}
