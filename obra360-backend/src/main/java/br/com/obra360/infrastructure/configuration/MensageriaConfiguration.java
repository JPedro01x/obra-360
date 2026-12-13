package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.MensageriaStatusPort;
import br.com.obra360.application.usecase.ConsultarStatusMensageria;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class MensageriaConfiguration {
    @Bean ConsultarStatusMensageria consultarStatusMensageria(MensageriaStatusPort port) {
        return new ConsultarStatusMensageria(port);
    }
}
