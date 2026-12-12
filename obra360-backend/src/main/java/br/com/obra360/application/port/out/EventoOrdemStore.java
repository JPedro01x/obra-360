package br.com.obra360.application.port.out;

import java.time.OffsetDateTime;
import java.util.function.Consumer;

public interface EventoOrdemStore {
    record Evento(String id, Long empresaId, Long destinatarioId, Long ordemId, String protocolo,
        OffsetDateTime criadoEm) {}

    interface Entrega {
        Evento evento();
        boolean destinatarioAtivoNaEmpresa();
        void notificar(String chave, String mensagem);
        void registrarProcessamento(OffsetDateTime instante);
    }

    void registrar(Evento evento);
    void processarSePendente(String id, Consumer<Entrega> acao);
}
