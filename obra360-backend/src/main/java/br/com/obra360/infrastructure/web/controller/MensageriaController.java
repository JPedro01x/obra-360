package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.service.MensageriaFalhasService;
import br.com.obra360.application.usecase.ConsultarStatusMensageria;
import br.com.obra360.infrastructure.security.TenantContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/workspace/mensageria")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','AUDITOR')")
public class MensageriaController {
    private final boolean enabled;
    private final ConsultarStatusMensageria status;
    private final MensageriaFalhasService failures;

    public MensageriaController(
            @Value("${obra360.messaging.enabled:false}") boolean enabled,
            ConsultarStatusMensageria status,
            MensageriaFalhasService failures) {
        this.enabled = enabled;
        this.status = status;
        this.failures = failures;
    }

    @GetMapping
    public ConsultarStatusMensageria.Status status() {
        return status.consultar(TenantContext.getCurrentTenant(), enabled);
    }

    @GetMapping("/falhas")
    public Object failures(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size) {
        return failures.listar(page, size);
    }

    @PostMapping("/falhas/{id}/reprocessar")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA')")
    public Object replay(@PathVariable String id, Authentication actor) {
        if (id == null || !id.matches("[0-9a-f-]{36}"))
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND);
        return failures.reprocessar(id, Long.valueOf(actor.getName()));
    }
}
