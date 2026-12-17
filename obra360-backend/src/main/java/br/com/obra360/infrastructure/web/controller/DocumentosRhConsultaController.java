package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.model.PaginaDocumentosRh;
import br.com.obra360.application.usecase.ListarDocumentosRh;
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
public class DocumentosRhConsultaController {
    private final ListarDocumentosRh listarDocumentosRh;

    public DocumentosRhConsultaController(ListarDocumentosRh listarDocumentosRh) {
        this.listarDocumentosRh = listarDocumentosRh;
    }

    @GetMapping("/documentos")
    public PaginaDocumentosRh listar(@RequestParam(required = false) Long funcionarioId,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "25") int size,
                                     @RequestParam(defaultValue = "false") boolean incluirArquivados,
                                     Authentication authentication) {
        if (page < 0 || page > 100000 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Página inválida.");
        }
        return listarDocumentosRh.executar(TenantContext.getCurrentTenant(),
                Long.valueOf(authentication.getName()), funcionarioId, page, size, incluirArquivados);
    }
}
