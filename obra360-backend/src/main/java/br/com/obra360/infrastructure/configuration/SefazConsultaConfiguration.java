package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.SefazConsultaPort;
import br.com.obra360.application.usecase.ConsultarSefaz;
import br.com.obra360.domain.service.ValidadorSefazDomainService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class SefazConsultaConfiguration {
    @Bean ConsultarSefaz consultarSefaz(SefazConsultaPort port, ValidadorSefazDomainService validator) {
        return new ConsultarSefaz(port, validator);
    }
}
