package br.com.obra360.application.usecase;

import br.com.obra360.application.model.StatusMensageria;
import br.com.obra360.application.port.out.MensageriaStatusPort;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Objects;

public final class ConsultarStatusMensageria {
    private final MensageriaStatusPort statusPort;
    private final Clock clock;

    public ConsultarStatusMensageria(MensageriaStatusPort statusPort, Clock clock) {
        this.statusPort = Objects.requireNonNull(statusPort);
        this.clock = Objects.requireNonNull(clock);
    }

    public StatusMensageria executar(Long empresaId, boolean habilitada) {
        if (empresaId == null || empresaId <= 0) throw new IllegalArgumentException("Empresa inválida.");
        var metricas = statusPort.consultar(empresaId, OffsetDateTime.now(clock).minusMinutes(5));
        boolean atencao = metricas.falhasConsumo() > 0 || metricas.atrasados() > 0 ||
            (!habilitada && metricas.pendentesPublicacao() + metricas.aguardandoProcessamento() > 0);
        return new StatusMensageria(habilitada, metricas.pendentesPublicacao(), metricas.aguardandoProcessamento(),
            metricas.processados(), metricas.falhasConsumo(), metricas.atrasados(), atencao);
    }
}
