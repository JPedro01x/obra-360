package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.GestaoComplementarPort;
import br.com.obra360.application.usecase.GerenciarUnidadesECotacoes;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class GestaoComplementarConfiguration {
    @Bean GerenciarUnidadesECotacoes gerenciarUnidadesECotacoes(GestaoComplementarPort port) {
        return new GerenciarUnidadesECotacoes(port);
    }
}
