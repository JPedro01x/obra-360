package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.ConvitesPort;
import br.com.obra360.application.usecase.GerenciarConvites;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class GerenciarConvitesConfiguration {
    @Bean GerenciarConvites gerenciarConvites(ConvitesPort port) { return new GerenciarConvites(port); }
}
