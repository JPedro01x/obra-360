package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.ReservarUnidadeImobiliariaPort;

public final class ReservarUnidadeCorretor {
    private final ReservarUnidadeImobiliariaPort reservations;

    public ReservarUnidadeCorretor(ReservarUnidadeImobiliariaPort reservations) {
        this.reservations = reservations;
    }

    public void executar(long empresaId, long corretorId, long unidadeId) {
        if (empresaId < 1 || corretorId < 1 || unidadeId < 1) {
            throw new IllegalArgumentException("Identificadores da reserva inválidos.");
        }
        reservations.reservar(empresaId, corretorId, unidadeId);
    }
}
