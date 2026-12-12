package br.com.obra360.application.port.out;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface RhHistoricoPort {
    record Evento(Long empresaId, Long funcionarioId, Long autorId, String tipo, String motivo,
        LocalDate data, Map<String, Object> anterior, Map<String, Object> atual, List<String> campos) {}

    String estrutura(Long id);
    String projeto(Long id);
    String equipe(Long id);
    boolean temHistorico(Long empresaId, Long funcionarioId);
    void registrar(Evento evento);
}
