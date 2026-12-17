package br.com.obra360.infrastructure.config;

import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.WorkspaceRecordsReadPort;
import br.com.obra360.application.usecase.ListarRegistrosWorkspace;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WorkspaceRecordsConfiguration {
    @Bean
    ListarRegistrosWorkspace listarRegistrosWorkspace(WorkspaceRecordsReadPort records, CurrentTenantPort tenant) {
        return new ListarRegistrosWorkspace(records, tenant);
    }
}
