package br.com.obra360.application.model;

import java.util.List;

public record PaginaNotificacoes(List<NotificacaoResumo> items, long naoLidas, long total) {
    public PaginaNotificacoes {
        items = List.copyOf(items);
    }
}
