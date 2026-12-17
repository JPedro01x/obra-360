package br.com.obra360.application.port.out;

import br.com.obra360.application.model.NovoConvitePersistencia;

public interface ConvitesMutationPort {
    String criar(NovoConvitePersistencia convite);
    void revogar(long empresaId, String conviteId, long operadorId);
    void aceitar(String tokenHash, String nome, String senha);
}
