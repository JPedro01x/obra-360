package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.MedicaoFisicaDetalhesReadPort;
import br.com.obra360.application.usecase.ConsultarDetalhesMedicaoFisica;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class MedicaoFisicaDetalhesConfiguration {
    @Bean
    ConsultarDetalhesMedicaoFisica consultarDetalhesMedicaoFisica(MedicaoFisicaDetalhesReadPort port) {
        return new ConsultarDetalhesMedicaoFisica(port);
    }
}
