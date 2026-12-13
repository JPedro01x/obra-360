package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.port.out.ArquivadosPort;
import br.com.obra360.application.usecase.GerenciarArquivados;
import br.com.obra360.infrastructure.security.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/workspace/arquivados")
@RequiredArgsConstructor
public class ArquivadosController {
    private final GerenciarArquivados gerenciarArquivados;

    @GetMapping("/{category}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or (hasRole('RH') and (#category == 'candidatos' or #category == 'lancamentos'))")
    public ArquivadosPort.Page listar(@PathVariable String category, @RequestParam(defaultValue = "0") int page) {
        return gerenciarArquivados.listar(empresaId(), category, page);
    }

    @PostMapping("/{category}/{id}/restaurar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('SUPER_ADMIN') or (hasRole('RH') and (#category == 'candidatos' or #category == 'lancamentos'))")
    public void restaurar(@PathVariable String category, @PathVariable Long id, Authentication authentication) {
        gerenciarArquivados.restaurar(empresaId(), usuarioId(authentication), category, id);
    }

    @DeleteMapping("/{category}/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public void excluir(@PathVariable String category, @PathVariable Long id,
            @RequestBody Confirmation confirmation, Authentication authentication) {
        gerenciarArquivados.excluirDefinitivamente(empresaId(), usuarioId(authentication), category, id, confirmation.nome());
    }

    private long empresaId() { return TenantContext.getCurrentTenant(); }
    private long usuarioId(Authentication authentication) { return Long.parseLong(authentication.getName()); }

    public record Confirmation(String nome) { }
}
