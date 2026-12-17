package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.AutenticarGooglePort;
import br.com.obra360.application.usecase.AutenticarUsuarioGoogle;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class AutenticacaoGoogleConfiguration {
    @Bean
    AutenticarUsuarioGoogle autenticarUsuarioGoogle(AutenticarGooglePort port) {
        return new AutenticarUsuarioGoogle(port);
    }
}
