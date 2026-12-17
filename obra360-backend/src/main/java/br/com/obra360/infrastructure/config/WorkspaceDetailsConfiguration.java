package br.com.obra360.infrastructure.config;

import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.WorkspaceDetailsReadPort;
import br.com.obra360.application.usecase.ConsultarDetalhesWorkspace;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WorkspaceDetailsConfiguration {
    @Bean
    ConsultarDetalhesWorkspace consultarDetalhesWorkspace(WorkspaceDetailsReadPort details, CurrentTenantPort tenant) {
        return new ConsultarDetalhesWorkspace(details, tenant);
    }
}
