package br.com.obra360.infrastructure.messaging;

import br.com.obra360.application.model.FalhaMensagemRecebida;
import br.com.obra360.application.usecase.RegistrarFalhaMensageria;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.listener.ConsumerRecordRecoverer;
import org.springframework.stereotype.Component;
import java.util.Objects;

@Component
public class MensageriaFalhaRecoverer implements ConsumerRecordRecoverer {
    private final RegistrarFalhaMensageria registrar;
    public MensageriaFalhaRecoverer(RegistrarFalhaMensageria registrar) { this.registrar = registrar; }

    @Override public void accept(ConsumerRecord<?, ?> record, Exception exception) {
        Throwable cause = exception;
        for (int depth = 0; cause != null && depth < 8 && cause.getCause() != null && cause.getCause() != cause; depth++) cause = cause.getCause();
        String errorType = cause == null ? "Erro" : cause.getClass().getSimpleName();
        registrar.executar(new FalhaMensagemRecebida(record.topic(), record.partition(), record.offset(),
            Objects.toString(record.value(), ""), errorType, null));
    }
}
