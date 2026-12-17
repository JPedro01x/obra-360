package br.com.obra360.infrastructure.config;

import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.WorkspaceAuditReadPort;
import br.com.obra360.application.usecase.ListarAuditoriaWorkspace;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WorkspaceAuditConfiguration {
    @Bean
    ListarAuditoriaWorkspace listarAuditoriaWorkspace(WorkspaceAuditReadPort audit, CurrentTenantPort tenant) {
        return new ListarAuditoriaWorkspace(audit, tenant);
    }
}
