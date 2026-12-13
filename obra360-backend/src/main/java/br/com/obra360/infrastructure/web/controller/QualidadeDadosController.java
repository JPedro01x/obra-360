package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.usecase.ConsultarDiagnosticoQualidade;
import br.com.obra360.infrastructure.security.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workspace/dados")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class QualidadeDadosController {
    private final ConsultarDiagnosticoQualidade diagnose;

    @GetMapping("/diagnostico")
    public ConsultarDiagnosticoQualidade.Diagnostico diagnose() {
        return diagnose.executar(TenantContext.getCurrentTenant());
    }
}
