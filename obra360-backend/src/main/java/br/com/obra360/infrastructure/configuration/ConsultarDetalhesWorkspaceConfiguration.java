package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.WorkspaceDetailsPort;
import br.com.obra360.application.usecase.ConsultarDetalhesWorkspace;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConsultarDetalhesWorkspaceConfiguration {
    @Bean
    ConsultarDetalhesWorkspace consultarDetalhesWorkspace(WorkspaceDetailsPort port) {
        return new ConsultarDetalhesWorkspace(port);
    }
}
