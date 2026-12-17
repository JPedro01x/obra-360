package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.model.PlantaPublicadaDetalhe;
import br.com.obra360.application.model.PlantaPublicadaResumo;
import br.com.obra360.application.usecase.ConsultarPlantaPublicadaCliente;
import br.com.obra360.application.usecase.ListarPlantasPublicadasCliente;
import br.com.obra360.infrastructure.security.TenantContext;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class PlantaPublicadaClienteController {
    private final ListarPlantasPublicadasCliente listarPlantasPublicadasCliente;
    private final ConsultarPlantaPublicadaCliente consultarPlantaPublicadaCliente;

    public PlantaPublicadaClienteController(ListarPlantasPublicadasCliente listarPlantasPublicadasCliente,
                                            ConsultarPlantaPublicadaCliente consultarPlantaPublicadaCliente) {
        this.listarPlantasPublicadasCliente = listarPlantasPublicadasCliente;
        this.consultarPlantaPublicadaCliente = consultarPlantaPublicadaCliente;
    }

    @GetMapping("/api/v1/portal/unidades/{unitId}/plantas")
    @PreAuthorize("hasRole('CLIENTE')")
    public List<PlantaPublicadaResumo> listar(@PathVariable Long unitId, Authentication authentication) {
        return listarPlantasPublicadasCliente.executar(TenantContext.getCurrentTenant(),
                Long.valueOf(authentication.getName()), unitId);
    }

    @GetMapping("/api/v1/portal/unidades/{unitId}/plantas/{modelId}")
    @PreAuthorize("hasRole('CLIENTE')")
    public PlantaPublicadaDetalhe consultar(@PathVariable Long unitId, @PathVariable Long modelId,
                                            Authentication authentication) {
        return consultarPlantaPublicadaCliente.executar(TenantContext.getCurrentTenant(),
                Long.valueOf(authentication.getName()), unitId, modelId);
    }
}
