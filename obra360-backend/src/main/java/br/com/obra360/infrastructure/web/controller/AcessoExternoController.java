package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.model.NovoAcessoExterno;
import br.com.obra360.application.usecase.ConcederAcessoExterno;
import br.com.obra360.application.usecase.RevogarAcessoExterno;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
public class AcessoExternoController {
    private final ConcederAcessoExterno concederAcessoExterno;
    private final RevogarAcessoExterno revogarAcessoExterno;

    public AcessoExternoController(ConcederAcessoExterno concederAcessoExterno,
                                   RevogarAcessoExterno revogarAcessoExterno) {
        this.concederAcessoExterno = concederAcessoExterno;
        this.revogarAcessoExterno = revogarAcessoExterno;
    }

    @PostMapping("/api/v1/workspace/acessos")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public br.com.obra360.application.model.AcessoExterno grant(
            @Valid @RequestBody Grant request, Authentication authentication) {
        return concederAcessoExterno.executar(TenantContext.getCurrentTenant(),
                Long.valueOf(authentication.getName()), new NovoAcessoExterno(request.usuarioId(),
                        request.projetoObraId(), request.unidadeImobiliariaId(), request.fornecedorB2bId()));
    }

    @DeleteMapping("/api/v1/workspace/acessos/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@PathVariable @Positive Long id, Authentication authentication) {
        revogarAcessoExterno.executar(TenantContext.getCurrentTenant(),
                Long.valueOf(authentication.getName()), id);
    }

    public record Grant(@NotNull @Positive Long usuarioId, @NotNull @Positive Long projetoObraId,
                        @Positive Long unidadeImobiliariaId, @Positive Long fornecedorB2bId) { }
}
