package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.ObraCatalogoReadPort;
import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.usecase.ListObrasPorEmpresa;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ObraCatalogoConfiguration {
    @Bean ListObrasPorEmpresa listObrasPorEmpresa(ObraCatalogoReadPort readPort, CurrentTenantPort tenant) {
        return new ListObrasPorEmpresa(readPort, tenant);
    }
}
