package br.com.obra360.infrastructure.messaging;

import br.com.obra360.application.model.FalhaMensagemRecebida;
import br.com.obra360.application.usecase.RegistrarFalhaMensageria;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class MensageriaFalhaRecovererTest {
    @Test void recordsKafkaFailureEvenWhenContainerProvidesNoException() {
        var registrar = mock(RegistrarFalhaMensageria.class);
        var recoverer = new MensageriaFalhaRecoverer(registrar);
        var record = new ConsumerRecord<String, String>("obra360.eventos", 0, 27L, "key", "event-id");

        recoverer.accept(record, null);

        var failure = org.mockito.ArgumentCaptor.forClass(FalhaMensagemRecebida.class);
        verify(registrar).executar(failure.capture());
        assertEquals("Erro", failure.getValue().tipoErro());
        assertEquals("event-id", failure.getValue().valor());
    }
}
