package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.GerenciarSessoesPort;
import br.com.obra360.application.usecase.GerenciarSessoes;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class GerenciarSessoesConfiguration {
    @Bean
    GerenciarSessoes gerenciarSessoes(GerenciarSessoesPort gerenciarSessoesPort) {
        return new GerenciarSessoes(gerenciarSessoesPort);
    }
}
