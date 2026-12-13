package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.usecase.ConsultarNotificacoes;
import br.com.obra360.application.port.out.NotificacoesPort;
import br.com.obra360.infrastructure.security.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/workspace/notificacoes")
@PreAuthorize("isAuthenticated()")
public class NotificacoesController {
    private final ConsultarNotificacoes notifications;

    public NotificacoesController(ConsultarNotificacoes notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    public NotificacoesPort.Pagina list(@RequestParam(defaultValue = "0") int page, Authentication auth) {
        return notifications.listar(TenantContext.getCurrentTenant(), Long.valueOf(auth.getName()), page);
    }

    @PostMapping("/{id}/ler")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void read(@PathVariable Long id, Authentication auth) {
        notifications.marcarComoLida(TenantContext.getCurrentTenant(), Long.valueOf(auth.getName()), id);
    }
}
