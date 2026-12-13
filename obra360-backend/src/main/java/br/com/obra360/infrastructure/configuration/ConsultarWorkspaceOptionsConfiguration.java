package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.WorkspaceOptionsPort;
import br.com.obra360.application.usecase.ConsultarWorkspaceOptions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConsultarWorkspaceOptionsConfiguration {
    @Bean
    ConsultarWorkspaceOptions consultarWorkspaceOptions(WorkspaceOptionsPort port) {
        return new ConsultarWorkspaceOptions(port);
    }
}
