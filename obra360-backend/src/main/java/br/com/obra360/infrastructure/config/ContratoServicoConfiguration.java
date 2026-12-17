package br.com.obra360.infrastructure.config;

import br.com.obra360.application.port.out.ContratoServicoPort;
import br.com.obra360.application.usecase.GerenciarContratosServico;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ContratoServicoConfiguration {
    @Bean GerenciarContratosServico gerenciarContratosServico(ContratoServicoPort contratos) {
        return new GerenciarContratosServico(contratos);
    }
}
