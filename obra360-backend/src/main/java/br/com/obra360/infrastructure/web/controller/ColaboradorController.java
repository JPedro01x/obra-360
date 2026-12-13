package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.port.out.PortalColaboradorPort;
import br.com.obra360.application.usecase.ConsultarPortalColaborador;
import br.com.obra360.infrastructure.security.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/workspace/colaborador")
@PreAuthorize("isAuthenticated()")
public class ColaboradorController {
    private final ConsultarPortalColaborador portal;

    public ColaboradorController(ConsultarPortalColaborador portal) {
        this.portal = portal;
    }

    @GetMapping
    public PortalColaboradorPort.Perfil profile(Authentication auth) {
        return portal.perfil(TenantContext.getCurrentTenant(), Long.valueOf(auth.getName()));
    }

    @GetMapping("/ponto")
    public PortalColaboradorPort.PaginaPontos attendance(@RequestParam(defaultValue = "0") int page,
                                                         Authentication auth) {
        return portal.pontos(TenantContext.getCurrentTenant(), Long.valueOf(auth.getName()), page);
    }

    @GetMapping("/folhas")
    public List<PortalColaboradorPort.Folha> payrolls(Authentication auth) {
        return portal.folhas(TenantContext.getCurrentTenant(), Long.valueOf(auth.getName()));
    }

    @GetMapping("/folhas/{id}")
    public PortalColaboradorPort.Demonstrativo statement(@PathVariable Long id, Authentication auth) {
        return portal.demonstrativo(TenantContext.getCurrentTenant(), Long.valueOf(auth.getName()), id);
    }
}
