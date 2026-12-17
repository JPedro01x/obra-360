package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.model.DecisaoPrivacidade;
import br.com.obra360.application.model.InformacaoPublicaPrivacidade;
import br.com.obra360.application.model.PreferenciasPrivacidade;
import br.com.obra360.application.usecase.ConsultarInformacoesPrivacidade;
import br.com.obra360.application.usecase.ConsultarPreferenciasPrivacidade;
import br.com.obra360.application.usecase.PrivacidadeException;
import br.com.obra360.application.usecase.SalvarPreferenciasPrivacidade;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/privacidade")
public class PrivacidadeController {
    private final ConsultarInformacoesPrivacidade consultarInformacoesPrivacidade;
    private final ConsultarPreferenciasPrivacidade consultarPreferenciasPrivacidade;
    private final SalvarPreferenciasPrivacidade salvarPreferenciasPrivacidade;

    public PrivacidadeController(ConsultarInformacoesPrivacidade consultarInformacoesPrivacidade,
            ConsultarPreferenciasPrivacidade consultarPreferenciasPrivacidade,
            SalvarPreferenciasPrivacidade salvarPreferenciasPrivacidade) {
        this.consultarInformacoesPrivacidade = consultarInformacoesPrivacidade;
        this.consultarPreferenciasPrivacidade = consultarPreferenciasPrivacidade;
        this.salvarPreferenciasPrivacidade = salvarPreferenciasPrivacidade;
    }

    @GetMapping("/publico")
    public InformacaoPublicaPrivacidade publicInfo() { return consultarInformacoesPrivacidade.executar(); }

    @GetMapping("/preferencias")
    @PreAuthorize("isAuthenticated()")
    public PreferenciasPrivacidade preferences(Authentication auth) {
        long id = Long.valueOf(auth.getName());
        return consultarPreferenciasPrivacidade.executar(id);
    }

    @PostMapping("/preferencias")
    @PreAuthorize("isAuthenticated()")
    public PreferenciasPrivacidade save(@RequestBody DecisaoPrivacidade decision, Authentication auth) {
        long id = Long.valueOf(auth.getName());
        try {
            return salvarPreferenciasPrivacidade.executar(id, decision);
        } catch (PrivacidadeException exception) {
            switch (exception.motivo()) {
                case VERSAO_DESATUALIZADA, MARKETING_OBRIGATORIO -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Atualize a página e confira os termos vigentes.");
                case USUARIO_FORA_DA_EMPRESA -> throw new ResponseStatusException(HttpStatus.FORBIDDEN);
                case ACEITE_OBRIGATORIO -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Confirme o aceite dos termos.");
            }
            throw new IllegalStateException("Motivo de erro de privacidade não tratado", exception);
        }
    }
}
