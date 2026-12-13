package br.com.obra360.application.port.out;

public interface PrivacidadePort {
    record Preferencias(boolean aceitou, boolean marketing) {}
    enum Resultado { SALVO, ACEITE_NECESSARIO, USUARIO_FORA_DA_EMPRESA }
    Preferencias consultar(Long usuarioId, String versao);
    Resultado salvar(Long usuarioId, Long empresaId, String versao, boolean aceitou, boolean marketing);
}
