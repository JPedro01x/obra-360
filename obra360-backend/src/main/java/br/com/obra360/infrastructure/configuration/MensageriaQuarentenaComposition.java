package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.MensageriaQuarentenaPort;
import br.com.obra360.application.usecase.ListarFalhasMensageria;
import br.com.obra360.application.usecase.RegistrarFalhaMensageria;
import br.com.obra360.application.usecase.ReprocessarFalhaMensageria;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.time.Clock;

@Configuration(proxyBeanMethods = false)
public class MensageriaQuarentenaComposition {
    @Bean RegistrarFalhaMensageria registrarFalhaMensageria(MensageriaQuarentenaPort port, Clock notificacoesClock) {
        return new RegistrarFalhaMensageria(port, notificacoesClock);
    }
    @Bean ListarFalhasMensageria listarFalhasMensageria(MensageriaQuarentenaPort port) {
        return new ListarFalhasMensageria(port);
    }
    @Bean ReprocessarFalhaMensageria reprocessarFalhaMensageria(MensageriaQuarentenaPort port) {
        return new ReprocessarFalhaMensageria(port);
    }
}
