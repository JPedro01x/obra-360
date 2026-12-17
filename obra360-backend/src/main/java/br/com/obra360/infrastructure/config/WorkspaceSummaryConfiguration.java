package br.com.obra360.infrastructure.config;

import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.WorkspaceSummaryReadPort;
import br.com.obra360.application.usecase.ConsultarResumoWorkspace;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WorkspaceSummaryConfiguration {
    @Bean
    ConsultarResumoWorkspace consultarResumoWorkspace(WorkspaceSummaryReadPort summary, CurrentTenantPort tenant) {
        return new ConsultarResumoWorkspace(summary, tenant);
    }
}
