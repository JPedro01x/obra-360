package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.PreparacaoTrabalhistaPort;
import br.com.obra360.application.usecase.PrepararExportacaoTrabalhista;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class PreparacaoTrabalhistaConfiguration {
    @Bean
    PrepararExportacaoTrabalhista prepararExportacaoTrabalhista(PreparacaoTrabalhistaPort port) {
        return new PrepararExportacaoTrabalhista(port);
    }
}
