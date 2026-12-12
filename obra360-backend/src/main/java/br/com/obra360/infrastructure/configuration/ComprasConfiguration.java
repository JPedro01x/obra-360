package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.ComprasPort;
import br.com.obra360.application.port.out.FinanceiroComprasPort;
import br.com.obra360.application.service.ComprasService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ComprasConfiguration {
    @Bean
    ComprasService comprasService(ComprasPort port, FinanceiroComprasPort finance) {
        return new ComprasService(port, finance);
    }
}
