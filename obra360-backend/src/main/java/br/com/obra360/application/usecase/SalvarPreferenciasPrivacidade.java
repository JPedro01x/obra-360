package br.com.obra360.application.usecase;

import br.com.obra360.application.model.DecisaoPrivacidade;
import br.com.obra360.application.model.PreferenciasPrivacidade;
import br.com.obra360.application.model.ResultadoAtualizacaoPrivacidade;
import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.PrivacidadePort;

public final class SalvarPreferenciasPrivacidade {
    private final PrivacidadePort privacidade;
    private final CurrentTenantPort tenant;
    public SalvarPreferenciasPrivacidade(PrivacidadePort privacidade, CurrentTenantPort tenant) {
        this.privacidade = privacidade; this.tenant = tenant;
    }

    public PreferenciasPrivacidade executar(long usuarioId, DecisaoPrivacidade decisao) {
        if (decisao == null || !ConsultarInformacoesPrivacidade.VERSAO.equals(decisao.versao()))
            throw new PrivacidadeException(PrivacidadeException.Motivo.VERSAO_DESATUALIZADA);
        if (decisao.marketing() == null)
            throw new PrivacidadeException(PrivacidadeException.Motivo.MARKETING_OBRIGATORIO);
        ResultadoAtualizacaoPrivacidade resultado = privacidade.salvarPreferencias(usuarioId, tenant.currentTenantId(),
            ConsultarInformacoesPrivacidade.VERSAO, decisao.aceitou(), decisao.marketing());
        if (resultado instanceof ResultadoAtualizacaoPrivacidade.Salvo salvo) return salvo.preferencias();
        if (resultado instanceof ResultadoAtualizacaoPrivacidade.UsuarioForaDaEmpresa)
            throw new PrivacidadeException(PrivacidadeException.Motivo.USUARIO_FORA_DA_EMPRESA);
        throw new PrivacidadeException(PrivacidadeException.Motivo.ACEITE_OBRIGATORIO);
    }
}
