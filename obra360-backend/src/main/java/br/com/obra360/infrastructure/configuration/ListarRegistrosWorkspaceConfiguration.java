package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.WorkspaceListPort;
import br.com.obra360.application.usecase.ListarRegistrosWorkspace;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ListarRegistrosWorkspaceConfiguration {
    @Bean
    ListarRegistrosWorkspace listarRegistrosWorkspace(WorkspaceListPort port) {
        return new ListarRegistrosWorkspace(port);
    }
}
