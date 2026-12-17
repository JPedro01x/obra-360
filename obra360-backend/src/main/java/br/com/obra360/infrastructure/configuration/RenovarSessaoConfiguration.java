package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.RenovarSessaoPort;
import br.com.obra360.application.usecase.RenovarSessao;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class RenovarSessaoConfiguration {
    @Bean
    RenovarSessao renovarSessao(RenovarSessaoPort renovarSessaoPort) {
        return new RenovarSessao(renovarSessaoPort);
    }
}
