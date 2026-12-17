package br.com.obra360.infrastructure.messaging;

import br.com.obra360.application.port.out.ProcessarEventoMensageriaPort;
import br.com.obra360.application.service.MensageriaOrdensService;
import org.springframework.stereotype.Component;

@Component
public class MensageriaEventConsumerAdapter implements ProcessarEventoMensageriaPort {
    private final MensageriaOrdensService consumer;
    public MensageriaEventConsumerAdapter(MensageriaOrdensService consumer) { this.consumer = consumer; }
    @Override public void processar(String eventoId) { consumer.processar(eventoId); }
}
