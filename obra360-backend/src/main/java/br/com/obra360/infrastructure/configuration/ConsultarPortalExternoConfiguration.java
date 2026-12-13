package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.PortalExternoConsultaPort;
import br.com.obra360.application.usecase.ConsultarPortalExterno;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ConsultarPortalExternoConfiguration {
    @Bean ConsultarPortalExterno consultarPortalExterno(PortalExternoConsultaPort port) {
        return new ConsultarPortalExterno(port);
    }
}
