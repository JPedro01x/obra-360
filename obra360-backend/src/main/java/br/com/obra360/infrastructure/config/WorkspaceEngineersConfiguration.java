package br.com.obra360.infrastructure.config;

import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.WorkspaceEngineersReadPort;
import br.com.obra360.application.usecase.ListarEngenheirosWorkspace;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WorkspaceEngineersConfiguration {
    @Bean
    ListarEngenheirosWorkspace listarEngenheirosWorkspace(WorkspaceEngineersReadPort engineers, CurrentTenantPort tenant) {
        return new ListarEngenheirosWorkspace(engineers, tenant);
    }
}
