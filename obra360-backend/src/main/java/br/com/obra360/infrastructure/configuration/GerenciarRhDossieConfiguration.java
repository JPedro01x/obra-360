package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.RhDossiePort;
import br.com.obra360.application.usecase.GerenciarRhDossie;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GerenciarRhDossieConfiguration {
    @Bean
    GerenciarRhDossie gerenciarRhDossie(RhDossiePort port) {
        return new GerenciarRhDossie(port);
    }
}
