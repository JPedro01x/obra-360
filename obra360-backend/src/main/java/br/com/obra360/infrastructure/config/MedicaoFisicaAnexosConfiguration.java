package br.com.obra360.infrastructure.config;

import br.com.obra360.application.port.out.MedicaoFisicaAnexoPort;
import br.com.obra360.application.usecase.GerenciarAnexosMedicaoFisica;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MedicaoFisicaAnexosConfiguration {
    @Bean
    GerenciarAnexosMedicaoFisica gerenciarAnexosMedicaoFisica(MedicaoFisicaAnexoPort anexos) {
        return new GerenciarAnexosMedicaoFisica(anexos);
    }
}
