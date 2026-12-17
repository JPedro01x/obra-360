package br.com.obra360.application.port.out;

import br.com.obra360.application.model.SessaoRenovada;

import java.util.Optional;

public interface RenovarSessaoPort {
    Optional<SessaoRenovada> renovar(String refreshToken);
}
