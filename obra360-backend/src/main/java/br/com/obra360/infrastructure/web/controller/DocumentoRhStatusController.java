package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.model.DocumentoRhResumo;
import br.com.obra360.application.usecase.AtualizarStatusDocumentoRh;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workspace/rh")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','RH')")
public class DocumentoRhStatusController {
    private final AtualizarStatusDocumentoRh atualizarStatusDocumentoRh;

    public DocumentoRhStatusController(AtualizarStatusDocumentoRh atualizarStatusDocumentoRh) {
        this.atualizarStatusDocumentoRh = atualizarStatusDocumentoRh;
    }

    @PatchMapping("/documentos/{id}/arquivo-status")
    public DocumentoRhResumo atualizar(@PathVariable Long id, @Valid @RequestBody ArchiveRequest request,
                                       Authentication authentication) {
        return atualizarStatusDocumentoRh.executar(TenantContext.getCurrentTenant(),
                Long.valueOf(authentication.getName()), id, request.arquivado(), request.versao());
    }

    public record ArchiveRequest(@NotNull Boolean arquivado, @Min(0) long versao) { }
}
