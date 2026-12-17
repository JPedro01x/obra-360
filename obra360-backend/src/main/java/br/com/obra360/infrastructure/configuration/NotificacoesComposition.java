package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.NotificacoesPort;
import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.NotificacaoAudiencePort;
import br.com.obra360.application.port.out.NotificacaoWritePort;
import br.com.obra360.application.usecase.ListarNotificacoes;
import br.com.obra360.application.usecase.MarcarNotificacaoComoLida;
import br.com.obra360.application.usecase.NotificacaoService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
public class NotificacoesComposition {
    @Bean
    Clock notificacoesClock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    ListarNotificacoes listarNotificacoes(NotificacoesPort port) {
        return new ListarNotificacoes(port);
    }

    @Bean
    MarcarNotificacaoComoLida marcarNotificacaoComoLida(NotificacoesPort port, Clock notificacoesClock) {
        return new MarcarNotificacaoComoLida(port, notificacoesClock);
    }

    @Bean
    NotificacaoService notificacaoService(CurrentTenantPort tenant, NotificacaoAudiencePort audience,
                                          NotificacaoWritePort write, Clock notificacoesClock) {
        return new NotificacaoService(tenant, audience, write, notificacoesClock);
    }
}
