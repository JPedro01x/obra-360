package br.com.obra360.application.port.out;

import br.com.obra360.application.model.IdentidadeGoogleVerificada;

public interface AutenticarGooglePort {
    String autenticar(IdentidadeGoogleVerificada identidade);
}
