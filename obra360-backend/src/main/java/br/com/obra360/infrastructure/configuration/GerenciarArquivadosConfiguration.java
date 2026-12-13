package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.ArquivadosPort;
import br.com.obra360.application.usecase.GerenciarArquivados;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GerenciarArquivadosConfiguration {
    @Bean
    GerenciarArquivados gerenciarArquivados(ArquivadosPort port) { return new GerenciarArquivados(port); }
}
