package br.com.obra360.infrastructure.config;

import br.com.obra360.application.port.out.AtendimentoPort;
import br.com.obra360.application.port.out.CurrentActorPort;
import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.usecase.GerenciarAtendimento;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AtendimentoConfiguration {
    @Bean
    GerenciarAtendimento gerenciarAtendimento(AtendimentoPort atendimentos, CurrentActorPort ator,
        CurrentTenantPort tenant) {
        return new GerenciarAtendimento(atendimentos, ator, tenant);
    }
}
