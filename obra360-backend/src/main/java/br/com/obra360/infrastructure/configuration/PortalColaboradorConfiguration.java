package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.PortalColaboradorPort;
import br.com.obra360.application.usecase.ConsultarPortalColaborador;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class PortalColaboradorConfiguration {
    @Bean
    ConsultarPortalColaborador consultarPortalColaborador(PortalColaboradorPort port) {
        return new ConsultarPortalColaborador(port);
    }
}
