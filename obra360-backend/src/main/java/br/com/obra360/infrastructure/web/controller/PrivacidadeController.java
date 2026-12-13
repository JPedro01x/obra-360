package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.usecase.GerenciarPreferenciasPrivacidade;
import br.com.obra360.infrastructure.security.TenantContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/privacidade")
public class PrivacidadeController {
    private final GerenciarPreferenciasPrivacidade preferences;
    private final String contact;
    private final String company;
    private final String taxId;
    private final String address;

    public PrivacidadeController(GerenciarPreferenciasPrivacidade preferences,
            @Value("${obra360.privacidade.email:}") String contact,
            @Value("${obra360.privacidade.empresa:}") String company,
            @Value("${obra360.privacidade.cnpj:}") String taxId,
            @Value("${obra360.privacidade.endereco:}") String address) {
        this.preferences = preferences;
        this.contact = contact;
        this.company = company;
        this.taxId = taxId;
        this.address = address;
    }

    @GetMapping("/publico")
    public PublicInfo publicInfo() {
        return new PublicInfo(GerenciarPreferenciasPrivacidade.VERSAO_ATUAL, contact, company, taxId, address);
    }

    @GetMapping("/preferencias")
    @PreAuthorize("isAuthenticated()")
    public GerenciarPreferenciasPrivacidade.Preferencias preferences(Authentication auth) {
        return preferences.consultar(Long.valueOf(auth.getName()));
    }

    @PostMapping("/preferencias")
    @PreAuthorize("isAuthenticated()")
    public GerenciarPreferenciasPrivacidade.Preferencias save(@RequestBody Decision decision, Authentication auth) {
        var request = decision == null ? null : new GerenciarPreferenciasPrivacidade.Decisao(
                decision.versao(), decision.aceitou(), decision.marketing());
        return preferences.salvar(Long.valueOf(auth.getName()), TenantContext.getCurrentTenant(), request);
    }

    public record PublicInfo(String versao, String email, String empresa, String cnpj, String endereco) {}
    public record Decision(String versao, boolean aceitou, Boolean marketing) {}
}
