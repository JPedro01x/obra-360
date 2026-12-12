package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.EventoOrdemStore;
import br.com.obra360.application.service.MensageriaOrdensService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class MensageriaOrdensConfiguration {
    @Bean
    MensageriaOrdensService mensageriaOrdensService(EventoOrdemStore store) {
        return new MensageriaOrdensService(store);
    }
}
