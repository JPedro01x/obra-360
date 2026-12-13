package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.ModelosObraConsultaPort;
import br.com.obra360.application.usecase.ConsultarModelosObra;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConsultarModelosObraConfiguration {
    @Bean
    ConsultarModelosObra consultarModelosObra(ModelosObraConsultaPort port) {
        return new ConsultarModelosObra(port);
    }
}
