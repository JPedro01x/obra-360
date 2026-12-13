package br.com.obra360.application.port.out;

import java.util.Map;
import java.util.Optional;

public interface DiagnosticoQualidadePort {
    record Dados(String ambienteDados, String cnpj, Map<String, Long> contagens,
                 Map<String, Long> perfisAtivos, long materiaisComObraInvalida,
                 long funcionariosComEstruturaInvalida, long materiaisSemCusto) {}
    Optional<Dados> consultar(Long empresaId);
}
