package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.AtendimentoPort;
import br.com.obra360.application.usecase.GerenciarAtendimento;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class AtendimentoConfiguration {
    @Bean GerenciarAtendimento gerenciarAtendimento(AtendimentoPort port) { return new GerenciarAtendimento(port); }
}
