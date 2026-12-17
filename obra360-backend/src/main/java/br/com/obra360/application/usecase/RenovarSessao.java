package br.com.obra360.application.usecase;

import br.com.obra360.application.model.SessaoRenovada;
import br.com.obra360.application.port.out.RenovarSessaoPort;

import java.util.Optional;

public class RenovarSessao {
    private final RenovarSessaoPort renovarSessao;

    public RenovarSessao(RenovarSessaoPort renovarSessao) {
        this.renovarSessao = renovarSessao;
    }

    public Optional<SessaoRenovada> executar(String refreshToken) {
        return renovarSessao.renovar(refreshToken);
    }
}
