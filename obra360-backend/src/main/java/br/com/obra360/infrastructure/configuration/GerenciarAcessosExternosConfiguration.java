package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.AcessosExternosPort;
import br.com.obra360.application.usecase.GerenciarAcessosExternos;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class GerenciarAcessosExternosConfiguration {
    @Bean GerenciarAcessosExternos gerenciarAcessosExternos(AcessosExternosPort port) {
        return new GerenciarAcessosExternos(port);
    }
}
