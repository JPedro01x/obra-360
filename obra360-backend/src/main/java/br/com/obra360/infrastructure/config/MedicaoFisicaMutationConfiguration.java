package br.com.obra360.infrastructure.config;

import br.com.obra360.application.port.out.MedicaoFisicaMutationPort;
import br.com.obra360.application.usecase.GerenciarMedicaoFisica;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MedicaoFisicaMutationConfiguration {
    @Bean
    GerenciarMedicaoFisica gerenciarMedicaoFisica(MedicaoFisicaMutationPort operacoes) {
        return new GerenciarMedicaoFisica(operacoes);
    }
}
