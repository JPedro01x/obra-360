package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.WorkspaceOverviewPort;
import br.com.obra360.application.usecase.ConsultarWorkspaceOverview;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WorkspaceOverviewConfiguration {
    @Bean
    ConsultarWorkspaceOverview consultarWorkspaceOverview(WorkspaceOverviewPort port) {
        return new ConsultarWorkspaceOverview(port);
    }
}
