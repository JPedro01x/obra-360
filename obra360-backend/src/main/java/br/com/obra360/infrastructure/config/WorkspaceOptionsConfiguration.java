package br.com.obra360.infrastructure.config;

import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.WorkspaceOptionsReadPort;
import br.com.obra360.application.usecase.BuscarOpcoesWorkspace;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WorkspaceOptionsConfiguration {
    @Bean
    BuscarOpcoesWorkspace buscarOpcoesWorkspace(WorkspaceOptionsReadPort options, CurrentTenantPort tenant) {
        return new BuscarOpcoesWorkspace(options, tenant);
    }
}
