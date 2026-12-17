package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.model.PaginaHistoricoRh;
import br.com.obra360.application.usecase.ConsultarHistoricoRh;
import br.com.obra360.infrastructure.security.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/workspace/rh")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','RH')")
public class HistoricoRhController {
    private final ConsultarHistoricoRh consultarHistoricoRh;

    public HistoricoRhController(ConsultarHistoricoRh consultarHistoricoRh) {
        this.consultarHistoricoRh = consultarHistoricoRh;
    }

    @GetMapping("/historico")
    public PaginaHistoricoRh consultar(@RequestParam(required = false) Long funcionarioId,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "25") int size,
                                       Authentication authentication) {
        if (page < 0 || page > 100000 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Página inválida.");
        }
        return consultarHistoricoRh.executar(TenantContext.getCurrentTenant(),
                Long.valueOf(authentication.getName()), funcionarioId, page, size);
    }
}
