package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.PrivacidadeException;
import br.com.obra360.application.port.out.PrivacidadePort;

public class GerenciarPreferenciasPrivacidade {
    public static final String VERSAO_ATUAL = "2026-12-06";
    public record Preferencias(String versao, boolean aceitou, boolean marketing) {}
    public record Decisao(String versao, boolean aceitou, Boolean marketing) {}
    private final PrivacidadePort port;

    public GerenciarPreferenciasPrivacidade(PrivacidadePort port) { this.port = port; }

    public Preferencias consultar(Long usuarioId) {
        var saved = port.consultar(usuarioId, VERSAO_ATUAL);
        return new Preferencias(VERSAO_ATUAL, saved.aceitou(), saved.marketing());
    }

    public Preferencias salvar(Long usuarioId, Long empresaId, Decisao decisao) {
        if (decisao == null || !VERSAO_ATUAL.equals(decisao.versao()) || decisao.marketing() == null)
            throw new PrivacidadeException(PrivacidadeException.Codigo.INVALIDO, "Atualize a página e confira os termos vigentes.");
        var result = port.salvar(usuarioId, empresaId, VERSAO_ATUAL, decisao.aceitou(), decisao.marketing());
        if (result == PrivacidadePort.Resultado.USUARIO_FORA_DA_EMPRESA)
            throw new PrivacidadeException(PrivacidadeException.Codigo.PROIBIDO, "Conta não pertence à empresa ativa.");
        if (result == PrivacidadePort.Resultado.ACEITE_NECESSARIO)
            throw new PrivacidadeException(PrivacidadeException.Codigo.INVALIDO, "Confirme o aceite dos termos.");
        return new Preferencias(VERSAO_ATUAL, true, decisao.marketing());
    }
}
