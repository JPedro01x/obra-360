package br.com.obra360.application.usecase;

import br.com.obra360.application.model.InformacaoPublicaPrivacidade;

public final class ConsultarInformacoesPrivacidade {
    public static final String VERSAO = "2026-12-06";
    private final String email;
    private final String empresa;
    private final String cnpj;
    private final String endereco;

    public ConsultarInformacoesPrivacidade(String email, String empresa, String cnpj, String endereco) {
        this.email = email; this.empresa = empresa; this.cnpj = cnpj; this.endereco = endereco;
    }

    public InformacaoPublicaPrivacidade executar() {
        return new InformacaoPublicaPrivacidade(VERSAO, email, empresa, cnpj, endereco);
    }
}
