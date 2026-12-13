package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.MensageriaStatusPort;

public class ConsultarStatusMensageria {
    public record Status(boolean habilitada, long pendentesPublicacao, long aguardandoProcessamento,
            long processados, long falhasConsumo, long atrasados, boolean requerAtencao) {}
    private final MensageriaStatusPort port;

    public ConsultarStatusMensageria(MensageriaStatusPort port) { this.port = port; }

    public Status consultar(Long empresaId, boolean habilitada) {
        var counts = port.consultar(empresaId);
        boolean attention = counts.falhasConsumo() > 0 || counts.atrasados() > 0
                || (!habilitada && counts.pendentesPublicacao() + counts.aguardandoProcessamento() > 0);
        return new Status(habilitada, counts.pendentesPublicacao(), counts.aguardandoProcessamento(),
                counts.processados(), counts.falhasConsumo(), counts.atrasados(), attention);
    }
}
