package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.model.PaginaNotificacoes;
import br.com.obra360.application.usecase.ListarNotificacoes;
import br.com.obra360.application.usecase.MarcarNotificacaoComoLida;
import br.com.obra360.application.usecase.NotificacaoNaoEncontradaException;
import br.com.obra360.application.usecase.PaginaNotificacoesInvalidaException;
import br.com.obra360.infrastructure.security.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/workspace/notificacoes")
@PreAuthorize("isAuthenticated()")
@RequiredArgsConstructor
public class NotificacoesController {
    private final ListarNotificacoes listarNotificacoes;
    private final MarcarNotificacaoComoLida marcarNotificacaoComoLida;

    @GetMapping
    public PaginaNotificacoes list(@RequestParam(defaultValue = "0") int page, Authentication auth) {
        try {
            return listarNotificacoes.execute(
                    TenantContext.getCurrentTenant(), Long.parseLong(auth.getName()), page);
        } catch (PaginaNotificacoesInvalidaException invalidPage) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
    }

    @PostMapping("/{id}/ler")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void read(@PathVariable Long id, Authentication auth) {
        try {
            marcarNotificacaoComoLida.execute(
                    id, TenantContext.getCurrentTenant(), Long.parseLong(auth.getName()));
        } catch (NotificacaoNaoEncontradaException missingOrForeign) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }
}
