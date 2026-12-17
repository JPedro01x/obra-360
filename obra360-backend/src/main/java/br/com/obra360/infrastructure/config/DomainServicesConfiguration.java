package br.com.obra360.infrastructure.config;

import br.com.obra360.domain.service.CalculadorAmortizacaoService;
import br.com.obra360.domain.service.ValidadorSefazDomainService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Composição dos serviços puros de domínio na borda do framework. */
@Configuration
public class DomainServicesConfiguration {

    @Bean
    ValidadorSefazDomainService validadorSefazDomainService() {
        return new ValidadorSefazDomainService();
    }

    @Bean
    CalculadorAmortizacaoService calculadorAmortizacaoService() {
        return new CalculadorAmortizacaoService();
    }
}
