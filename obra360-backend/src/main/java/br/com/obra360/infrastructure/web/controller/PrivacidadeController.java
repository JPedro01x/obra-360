package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.domain.entity.AceiteTermosEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/privacidade")
public class PrivacidadeController {
    private static final String VERSION = "2026-12-06";
    private final EntityManager em;
    private final String contact;
    private final String company;
    private final String taxId;
    private final String address;

    public PrivacidadeController(EntityManager em, @Value("${obra360.privacidade.email:}") String contact,
            @Value("${obra360.privacidade.empresa:}") String company,
            @Value("${obra360.privacidade.cnpj:}") String taxId,
            @Value("${obra360.privacidade.endereco:}") String address) {
        this.em = em;
        this.contact = contact;
        this.company = company;
        this.taxId = taxId;
        this.address = address;
    }

    @GetMapping("/publico")
    public PublicInfo publicInfo() { return new PublicInfo(VERSION, contact, company, taxId, address); }

    @GetMapping("/preferencias")
    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public Preferences preferences(Authentication auth) {
        return preferencesFor(find(Long.valueOf(auth.getName())));
    }

    @PostMapping("/preferencias")
    @PreAuthorize("isAuthenticated()")
    @Transactional
    public Preferences save(@RequestBody Decision decision, Authentication auth) {
        if (!VERSION.equals(decision.versao()) || decision.marketing() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Atualize a página e confira os termos vigentes.");
        var id = Long.valueOf(auth.getName());
        var user = em.find(UsuarioEntity.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (user == null || !user.getEmpresaId().equals(TenantContext.getCurrentTenant()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        var acceptance = find(id);
        if (acceptance == null) {
            if (!decision.aceitou()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Confirme o aceite dos termos.");
            acceptance = new AceiteTermosEntity(id, VERSION);
            em.persist(acceptance);
        }
        acceptance.definirMarketing(decision.marketing());
        return preferencesFor(acceptance);
    }

    private AceiteTermosEntity find(Long id) {
        return em.createQuery("from AceiteTermosEntity e where e.usuarioId=:user and e.versao=:version", AceiteTermosEntity.class)
            .setParameter("user", id).setParameter("version", VERSION).getResultList().stream().findFirst().orElse(null);
    }

    private Preferences preferencesFor(AceiteTermosEntity acceptance) {
        return new Preferences(VERSION, acceptance != null, acceptance != null && acceptance.aceitaMarketing());
    }

    public record PublicInfo(String versao, String email, String empresa, String cnpj, String endereco) {}
    public record Decision(String versao, boolean aceitou, Boolean marketing) {}
    public record Preferences(String versao, boolean aceitou, boolean marketing) {}
}
