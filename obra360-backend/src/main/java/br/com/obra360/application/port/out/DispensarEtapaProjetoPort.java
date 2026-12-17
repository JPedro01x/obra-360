package br.com.obra360.application.port.out;

public interface DispensarEtapaProjetoPort {
    void dispensar(long empresaId, long projetoId, String etapa, String justificativa, long usuarioId);
}
