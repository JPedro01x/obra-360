package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.usecase.ReservarUnidadeCorretor;
import br.com.obra360.infrastructure.security.TenantContext;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReservaUnidadeController {
    private final ReservarUnidadeCorretor reservarUnidadeCorretor;

    public ReservaUnidadeController(ReservarUnidadeCorretor reservarUnidadeCorretor) {
        this.reservarUnidadeCorretor = reservarUnidadeCorretor;
    }

    @PostMapping("/api/v1/portal/unidades/{id}/reservar")
    @PreAuthorize("hasRole('CORRETOR')")
    public void reservar(@PathVariable Long id, Authentication authentication) {
        reservarUnidadeCorretor.executar(TenantContext.getCurrentTenant(),
                Long.valueOf(authentication.getName()), id);
    }
}
