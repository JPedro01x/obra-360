package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.ConvitesMutationPort;
import java.util.Objects;

public final class RevogarConvite {
    private final ConvitesMutationPort convites;
    public RevogarConvite(ConvitesMutationPort convites) { this.convites = Objects.requireNonNull(convites); }
    public void executar(Long empresaId, String conviteId, Long operadorId) {
        if (empresaId == null || empresaId <= 0 || operadorId == null || operadorId <= 0 || conviteId == null)
            throw new IllegalArgumentException("Identificadores do convite são inválidos.");
        convites.revogar(empresaId, conviteId, operadorId);
    }
}
