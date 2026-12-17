package br.com.obra360.application.usecase;

import br.com.obra360.application.model.ResultadoReprocessamentoMensageria;
import br.com.obra360.application.port.out.MensageriaQuarentenaPort;
import java.util.Objects;

public final class ReprocessarFalhaMensageria {
    private static final java.util.regex.Pattern UUID = java.util.regex.Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    private final MensageriaQuarentenaPort quarentena;
    public ReprocessarFalhaMensageria(MensageriaQuarentenaPort quarentena) { this.quarentena = Objects.requireNonNull(quarentena); }

    public ResultadoReprocessamentoMensageria executar(Long empresaId, String falhaId, Long operadorId) {
        if (empresaId == null || empresaId <= 0 || operadorId == null || operadorId <= 0 || falhaId == null || !UUID.matcher(falhaId).matches())
            throw new IllegalArgumentException("Identificadores da falha são inválidos.");
        return quarentena.reprocessar(empresaId, falhaId, operadorId);
    }
}
