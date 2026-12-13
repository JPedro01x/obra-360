package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.RecursosHumanosConsultaPort;
import br.com.obra360.application.usecase.ConsultarRecursosHumanos;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConsultarRecursosHumanosConfiguration {
    @Bean
    ConsultarRecursosHumanos consultarRecursosHumanos(RecursosHumanosConsultaPort port) {
        return new ConsultarRecursosHumanos(port);
    }
}
