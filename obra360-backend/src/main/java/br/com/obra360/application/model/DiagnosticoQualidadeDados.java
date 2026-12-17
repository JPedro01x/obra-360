package br.com.obra360.application.model;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

public record DiagnosticoQualidadeDados(OffsetDateTime geradoEm, String ambienteDados,
                                         Map<String, Long> contagens, Map<String, Long> perfisAtivos,
                                         List<Alerta> alertas, boolean veracidadeComprovada, String escopo) {
    public record Alerta(String codigo, long quantidade, String mensagem) {}
}
