package br.com.obra360.application.port.out;

public interface ReservarUnidadeImobiliariaPort {
    void reservar(long empresaId, long corretorId, long unidadeId);
}
