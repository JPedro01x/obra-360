package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.MensageriaStatusPort;
import br.com.obra360.application.usecase.ConsultarStatusMensageria;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.time.Clock;

@Configuration(proxyBeanMethods = false)
public class MensageriaStatusComposition {
    @Bean
    ConsultarStatusMensageria consultarStatusMensageria(MensageriaStatusPort port, Clock notificacoesClock) {
        return new ConsultarStatusMensageria(port, notificacoesClock);
    }
}
