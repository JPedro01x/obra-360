package br.com.obra360.application.port.out;

import br.com.obra360.application.model.MensageriaMetricas;
import java.time.OffsetDateTime;

public interface MensageriaStatusPort {
    MensageriaMetricas consultar(long empresaId, OffsetDateTime corteAtraso);
}
