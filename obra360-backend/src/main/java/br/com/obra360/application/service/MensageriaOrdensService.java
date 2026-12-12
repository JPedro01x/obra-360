package br.com.obra360.application.service;

import br.com.obra360.application.port.out.EventoOrdemStore;
import br.com.obra360.application.port.out.EventoOrdemStore.Evento;
import java.time.OffsetDateTime;
import java.util.UUID;
import java.util.regex.Pattern;

public record MensageriaOrdensService(EventoOrdemStore store) {
    private static final Pattern ID = Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

    public void registrar(Long empresa, Long destinatario, Long ordem, String protocolo) {
        store.registrar(new Evento(UUID.randomUUID().toString(), empresa, destinatario, ordem,
            protocolo, OffsetDateTime.now()));
    }

    public void processar(String id) {
        if (id == null || !ID.matcher(id).matches()) {
            throw new IllegalArgumentException("Identificador de evento inválido.");
        }
        store.processarSePendente(id, entrega -> {
            var evento = entrega.evento();
            if (entrega.destinatarioAtivoNaEmpresa()) {
                entrega.notificar("ordem:" + evento.ordemId() + ":lider:atribuida",
                    "Nova ordem de serviço " + evento.protocolo() + " atribuída à sua equipe.");
            }
            entrega.registrarProcessamento(OffsetDateTime.now());
        });
    }
}
