package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.model.DiagnosticoQualidadeDados;
import br.com.obra360.application.usecase.DiagnosticarQualidadeDados;
import br.com.obra360.infrastructure.security.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/workspace/dados")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class QualidadeDadosController {
    private final DiagnosticarQualidadeDados diagnosticarQualidadeDados;

    @GetMapping("/diagnostico")
    public DiagnosticoQualidadeDados diagnose() {
        Long empresaId = TenantContext.getCurrentTenant();
        if (empresaId == null) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return diagnosticarQualidadeDados.executar(empresaId);
    }
}
