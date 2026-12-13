package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.SessoesAcessoPort;
import br.com.obra360.application.usecase.GerenciarSessoesAcesso;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class SessoesAcessoConfiguration {
    @Bean
    GerenciarSessoesAcesso gerenciarSessoesAcesso(SessoesAcessoPort port) {
        return new GerenciarSessoesAcesso(port);
    }
}
