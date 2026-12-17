package br.com.obra360.application.port.out;

import br.com.obra360.application.model.PreferenciasPrivacidade;
import br.com.obra360.application.model.ResultadoAtualizacaoPrivacidade;
import java.util.Optional;

public interface PrivacidadePort {
    Optional<PreferenciasPrivacidade> buscarPreferencias(long usuarioId, String versao);
    ResultadoAtualizacaoPrivacidade salvarPreferencias(long usuarioId, Long empresaId, String versao,
        boolean aceitou, boolean marketing);
}
