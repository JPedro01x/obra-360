package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.ContaPort;
import br.com.obra360.application.usecase.GerenciarConta;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class GerenciarContaConfiguration {
    @Bean GerenciarConta gerenciarConta(ContaPort port) { return new GerenciarConta(port); }
}
