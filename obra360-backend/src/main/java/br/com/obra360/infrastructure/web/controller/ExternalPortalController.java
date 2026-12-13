package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.port.out.AcessosExternosPort;
import br.com.obra360.application.port.out.PortalExternoConsultaPort;
import br.com.obra360.application.usecase.ConsultarPortalExterno;
import br.com.obra360.application.usecase.GerenciarAcessosExternos;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ExternalPortalController {
    private final GerenciarAcessosExternos accessManager;
    private final ConsultarPortalExterno portal;

    @PostMapping("/api/v1/workspace/acessos")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public AcessosExternosPort.Acesso grant(@Valid @RequestBody Grant request, Authentication authentication) {
        return accessManager.conceder(TenantContext.getCurrentTenant(), request.usuarioId(), request.projetoObraId(),
                request.unidadeImobiliariaId(), request.fornecedorB2bId(), Long.valueOf(authentication.getName()));
    }

    @DeleteMapping("/api/v1/workspace/acessos/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@PathVariable Long id, Authentication authentication) {
        accessManager.revogar(TenantContext.getCurrentTenant(), id, Long.valueOf(authentication.getName()));
    }

    @GetMapping("/api/v1/portal/unidades/{unitId}/plantas")
    @PreAuthorize("hasRole('CLIENTE')")
    public List<PortalExternoConsultaPort.Plano> clientPlans(@PathVariable Long unitId, Authentication authentication) {
        return portal.listarPlantas(TenantContext.getCurrentTenant(), Long.valueOf(authentication.getName()), unitId);
    }

    @GetMapping("/api/v1/portal/unidades/{unitId}/plantas/{modelId}")
    @PreAuthorize("hasRole('CLIENTE')")
    public PortalExternoConsultaPort.DocumentoPlano clientPlan(@PathVariable Long unitId, @PathVariable Long modelId,
                                                                Authentication authentication) {
        return portal.consultarPlanta(TenantContext.getCurrentTenant(), Long.valueOf(authentication.getName()), unitId, modelId);
    }

    @GetMapping("/api/v1/portal")
    public PortalExternoConsultaPort.Resumo snapshot(Authentication authentication) {
        return portal.consultarResumo(TenantContext.getCurrentTenant(), Long.valueOf(authentication.getName()));
    }

    @PostMapping("/api/v1/portal/chamados")
    @PreAuthorize("hasRole('CLIENTE')")
    @ResponseStatus(HttpStatus.CREATED)
    public AcessosExternosPort.Chamado ticket(@Valid @RequestBody Ticket request, Authentication authentication) {
        return accessManager.abrirChamado(TenantContext.getCurrentTenant(), Long.valueOf(authentication.getName()),
                request.unidadeId(), request.descricao(), request.categoria());
    }

    @PostMapping("/api/v1/portal/unidades/{id}/reservar")
    @PreAuthorize("hasRole('CORRETOR')")
    public void reserve(@PathVariable Long id, Authentication authentication) {
        accessManager.reservar(TenantContext.getCurrentTenant(), Long.valueOf(authentication.getName()), id);
    }

    @PostMapping("/api/v1/portal/propostas")
    @PreAuthorize("hasAnyRole('FORNECEDOR','LOCADOR_MAQUINAS')")
    @ResponseStatus(HttpStatus.CREATED)
    public AcessosExternosPort.Cotacao proposal(@Valid @RequestBody Proposal request, Authentication authentication) {
        return accessManager.enviarProposta(TenantContext.getCurrentTenant(), Long.valueOf(authentication.getName()),
                request.acessoId(), request.requisicaoId(), request.valor(), request.prazoDias(),
                Long.valueOf(authentication.getName()));
    }

    public record Grant(@NotNull @Positive Long usuarioId, @NotNull @Positive Long projetoObraId,
                        @Positive Long unidadeImobiliariaId, @Positive Long fornecedorB2bId) {}
    public record Ticket(@NotNull @Positive Long unidadeId, @NotBlank @Size(max = 10000) String descricao,
                         @NotBlank @Size(max = 50) String categoria) {}
    public record Proposal(@NotNull @Positive Long acessoId, @NotNull @Positive Long requisicaoId,
                           @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 13, fraction = 2) BigDecimal valor,
                           @Min(0) @Max(3650) int prazoDias) {}
}
