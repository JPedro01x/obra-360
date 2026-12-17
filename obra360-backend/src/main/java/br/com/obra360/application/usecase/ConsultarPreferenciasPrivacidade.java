package br.com.obra360.application.usecase;

import br.com.obra360.application.model.PreferenciasPrivacidade;
import br.com.obra360.application.port.out.PrivacidadePort;

public final class ConsultarPreferenciasPrivacidade {
    private final PrivacidadePort privacidade;
    public ConsultarPreferenciasPrivacidade(PrivacidadePort privacidade) { this.privacidade = privacidade; }

    public PreferenciasPrivacidade executar(long usuarioId) {
        return privacidade.buscarPreferencias(usuarioId, ConsultarInformacoesPrivacidade.VERSAO)
            .orElseGet(() -> new PreferenciasPrivacidade(ConsultarInformacoesPrivacidade.VERSAO, false, false));
    }
}
