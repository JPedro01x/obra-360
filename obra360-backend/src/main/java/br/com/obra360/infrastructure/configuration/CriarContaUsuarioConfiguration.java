package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.CriarContaUsuarioPort;
import br.com.obra360.application.usecase.CriarContaUsuario;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class CriarContaUsuarioConfiguration {
    @Bean
    CriarContaUsuario criarContaUsuario(CriarContaUsuarioPort criarContaUsuarioPort) {
        return new CriarContaUsuario(criarContaUsuarioPort);
    }
}
