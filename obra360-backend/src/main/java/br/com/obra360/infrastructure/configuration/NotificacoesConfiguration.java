package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.NotificacoesPort;
import br.com.obra360.application.usecase.ConsultarNotificacoes;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class NotificacoesConfiguration {
    @Bean ConsultarNotificacoes consultarNotificacoes(NotificacoesPort port) {
        return new ConsultarNotificacoes(port);
    }
}
