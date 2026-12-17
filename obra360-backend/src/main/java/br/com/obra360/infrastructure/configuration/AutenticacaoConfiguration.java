package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.AutenticarUsuarioPort;
import br.com.obra360.application.usecase.AutenticarUsuario;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class AutenticacaoConfiguration {
    @Bean
    AutenticarUsuario autenticarUsuario(AutenticarUsuarioPort autenticarUsuarioPort) {
        return new AutenticarUsuario(autenticarUsuarioPort);
    }
}
