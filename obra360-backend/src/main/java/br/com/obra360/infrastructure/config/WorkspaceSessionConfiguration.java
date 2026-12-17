package br.com.obra360.infrastructure.config;

import br.com.obra360.application.port.out.CurrentActorPort;
import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.WorkspaceSessionReadPort;
import br.com.obra360.application.usecase.ConsultarSessaoWorkspace;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WorkspaceSessionConfiguration {
    @Bean
    ConsultarSessaoWorkspace consultarSessaoWorkspace(WorkspaceSessionReadPort sessions, CurrentTenantPort tenant, CurrentActorPort actor) {
        return new ConsultarSessaoWorkspace(sessions, tenant, actor);
    }
}
