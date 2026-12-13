package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.ConfiguracaoProjetoPort;
import br.com.obra360.application.usecase.GerenciarConfiguracaoProjeto;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GerenciarConfiguracaoProjetoConfiguration {
    @Bean
    GerenciarConfiguracaoProjeto gerenciarConfiguracaoProjeto(ConfiguracaoProjetoPort port) {
        return new GerenciarConfiguracaoProjeto(port);
    }
}
