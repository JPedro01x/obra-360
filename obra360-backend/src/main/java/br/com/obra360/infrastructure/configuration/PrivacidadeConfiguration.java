package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.PrivacidadePort;
import br.com.obra360.application.usecase.GerenciarPreferenciasPrivacidade;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class PrivacidadeConfiguration {
    @Bean
    GerenciarPreferenciasPrivacidade gerenciarPreferenciasPrivacidade(PrivacidadePort port) {
        return new GerenciarPreferenciasPrivacidade(port);
    }
}
